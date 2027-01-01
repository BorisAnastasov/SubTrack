package com.subtrack.service.impl;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.subtrack.dto.response.CurrencyConversionResponse;
import com.subtrack.dto.response.ExchangeRatesResponse;
import com.subtrack.exception.exchange.ExchangeRateNotFoundException;
import com.subtrack.exception.exchange.ExchangeRateProviderException;
import com.subtrack.exception.exchange.InvalidExchangeRequestException;
import com.subtrack.service.ExchangeRateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExchangeRateServiceImpl implements ExchangeRateService {

    private record ExchangeRateApiResponse(
            String result,
            @JsonProperty("base_code") String baseCode,
            @JsonProperty("time_last_update_unix") Long timeLastUpdateUnix,
            Map<String, Double> rates) { }

    private static final String EXCHANGE_RATE_API_URL = "https://open.er-api.com/v6/latest/{base}";
    private static final String CACHE_KEY_PREFIX = "exchange-rates:v2:";
    private static final Pattern CURRENCY_CODE = Pattern.compile("[A-Z]{3}");
    private static final String LEGACY_BGN = "BGN";
    private static final BigDecimal BGN_PER_EUR = new BigDecimal("1.95583");
    public static final int SCALE = 10;

    private final RestClient.Builder restClientBuilder;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.exchange-rates.cache-ttl:6h}")
    private Duration cacheTtl;

    @Override
    public ExchangeRatesResponse getRates(String baseCurrency) {
        String base = normalizeCurrency(baseCurrency);
        if (LEGACY_BGN.equals(base)) {
            CachedRates eurRates = getCachedRates("EUR");
            Map<String, Double> bgnRates = new java.util.HashMap<>();
            bgnRates.put("EUR", BigDecimal.ONE.divide(BGN_PER_EUR, SCALE, RoundingMode.HALF_UP).doubleValue());
            eurRates.rates().forEach((currency, rate) ->
                    bgnRates.put(currency, BigDecimal.valueOf(rate)
                            .divide(BGN_PER_EUR, SCALE, RoundingMode.HALF_UP).doubleValue()));
            return new ExchangeRatesResponse(base, eurRates.rateDate(), Map.copyOf(bgnRates));
        }
        CachedRates cached = getCachedRates(base);
        return new ExchangeRatesResponse(base, cached.rateDate(), cached.rates());
    }

    @Override
    public CurrencyConversionResponse convert(BigDecimal amount, String fromCurrency, String toCurrency) {
        if (amount == null || amount.signum() < 0) {
            throw new InvalidExchangeRequestException("amount must be zero or greater");
        }
        String from = normalizeCurrency(fromCurrency);
        String to = normalizeCurrency(toCurrency);
        if (from.equals(to)) {
            return new CurrencyConversionResponse(amount, from, amount, to, BigDecimal.ONE, null);
        }
        ResolvedRate resolved = resolveExchangeRate(from, to);
        BigDecimal exchangeRate = resolved.exchangeRate();
        BigDecimal converted = amount.multiply(exchangeRate).setScale(2, RoundingMode.HALF_UP);
        return new CurrencyConversionResponse(
                amount, from, converted, to, exchangeRate, resolved.rateDate());
    }

    private ResolvedRate resolveExchangeRate(String from, String to) {
        if (LEGACY_BGN.equals(from)) {
            CachedRates eurRates = getCachedRates("EUR");
            BigDecimal eurToTarget = "EUR".equals(to)
                    ? BigDecimal.ONE
                    : getRate(eurRates, to, to, from);
            return new ResolvedRate(
                    eurToTarget.divide(BGN_PER_EUR, SCALE, RoundingMode.HALF_UP),
                    eurRates.rateDate());
        }

        CachedRates rates = getCachedRates(from);
        if (LEGACY_BGN.equals(to)) {
            BigDecimal fromToEur = "EUR".equals(from)
                    ? BigDecimal.ONE
                    : getRate(rates, "EUR", to, from);
            return new ResolvedRate(fromToEur.multiply(BGN_PER_EUR), rates.rateDate());
        }
        return new ResolvedRate(getRate(rates, to, to, from), rates.rateDate());
    }

    private BigDecimal getRate(CachedRates rates, String providerCurrency, String targetCurrency, String from) {
        Double rate = rates.rates().get(providerCurrency);
        if (rate == null || rate == 0.0) {
            throw new ExchangeRateNotFoundException(
                    "No exchange rate available from " + from + " to " + targetCurrency);
        }
        return BigDecimal.valueOf(rate);
    }

    private CachedRates getCachedRates(String baseCurrency) {
        String cacheKey = CACHE_KEY_PREFIX + baseCurrency;
        CachedRates cached = readCachedRates(cacheKey, baseCurrency);
        if (cached != null) {
            return cached;
        }
        return fetchAndCacheRates(baseCurrency, cacheKey);
    }

    private CachedRates readCachedRates(String cacheKey, String baseCurrency) {
        try {
            String cachedJson = redisTemplate.opsForValue().get(cacheKey);
            if (cachedJson == null) {
                return null;
            }
            CachedRates cachedRates = objectMapper.readValue(cachedJson, CachedRates.class);
            if (cachedRates.rates() != null && cachedRates.rateDate() != null) {
                return cachedRates;
            }
            log.warn("Ignoring invalid cached exchange rates for {}", baseCurrency);
        } catch (RedisConnectionFailureException exception) {
            log.warn("Redis unavailable while reading exchange rates for {}", baseCurrency, exception);
        } catch (JacksonException exception) {
            log.warn("Ignoring malformed cached exchange rates for {}", baseCurrency, exception);
        }
        return null;
    }

    private CachedRates fetchAndCacheRates(String baseCurrency, String cacheKey) {
        try {
            ExchangeRateApiResponse response = restClientBuilder.build()
                    .get()
                    .uri(EXCHANGE_RATE_API_URL, baseCurrency)
                    .retrieve()
                    .body(ExchangeRateApiResponse.class);
            if (response == null || !"success".equals(response.result()) || response.rates() == null
                    || response.rates().isEmpty() || response.timeLastUpdateUnix() == null
                    || response.timeLastUpdateUnix() <= 0 || !baseCurrency.equals(response.baseCode())) {
                throw new ExchangeRateProviderException(
                        HttpStatus.BAD_GATEWAY, "Exchange rate provider returned invalid data");
            }
            LocalDate rateDate = Instant.ofEpochSecond(response.timeLastUpdateUnix())
                    .atZone(ZoneOffset.UTC)
                    .toLocalDate();
            CachedRates fresh = new CachedRates(rateDate, Map.copyOf(response.rates()));
            try {
                redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(fresh), cacheTtl);
            } catch (JacksonException exception) {
                log.warn("Could not serialize exchange rates for Redis: {}", baseCurrency, exception);
            } catch (RedisConnectionFailureException exception) {
                log.warn("Redis unavailable while caching exchange rates for {}", baseCurrency, exception);
            }
            return fresh;
        } catch (RestClientException exception) {
            throw new ExchangeRateProviderException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Exchange rate provider is unavailable", exception);
        }
    }

    private String normalizeCurrency(String currency) {
        if (currency == null) {
            throw new InvalidExchangeRequestException("Currency is required");
        }
        String normalized = currency.trim().toUpperCase(Locale.ROOT);
        if (!CURRENCY_CODE.matcher(normalized).matches()) {
            throw new InvalidExchangeRequestException("Currency must be a three-letter code");
        }
        return normalized;
    }

    private record CachedRates(LocalDate rateDate, Map<String, Double> rates) {
    }

    private record ResolvedRate(BigDecimal exchangeRate, LocalDate rateDate) {
    }
}
