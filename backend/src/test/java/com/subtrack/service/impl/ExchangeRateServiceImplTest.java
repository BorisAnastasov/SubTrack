package com.subtrack.service.impl;

import com.subtrack.dto.response.CurrencyConversionResponse;
import com.subtrack.dto.response.ExchangeRatesResponse;
import com.subtrack.exception.exchange.ExchangeRateNotFoundException;
import com.subtrack.exception.exchange.ExchangeRateProviderException;
import com.subtrack.exception.exchange.InvalidExchangeRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(MockitoExtension.class)
class ExchangeRateServiceImplTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ExchangeRateServiceImpl exchangeRateService;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(restClientBuilder).build();
        ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
        exchangeRateService = new ExchangeRateServiceImpl(
                restClientBuilder, redisTemplate, objectMapper);
        ReflectionTestUtils.setField(exchangeRateService, "cacheTtl", Duration.ofHours(6));
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void testGetRatesSucceedsFromCache() {
        when(valueOperations.get("exchange-rates:v2:EUR")).thenReturn(
                "{\"rateDate\":\"2026-01-10\",\"rates\":{\"USD\":1.10,\"GBP\":0.85}}");

        ExchangeRatesResponse response = exchangeRateService.getRates(" eur ");

        assertEquals("EUR", response.baseCurrency());
        assertEquals(LocalDate.of(2026, 1, 10), response.rateDate());
        assertEquals(1.10, response.rates().get("USD"));
        mockServer.verify();
    }

    @Test
    void testGetRatesSucceedsFromProvider() {
        mockServer.expect(requestTo(
                        "https://open.er-api.com/v6/latest/EUR"))
                .andRespond(withSuccess(
                        "{\"result\":\"success\",\"base_code\":\"EUR\",\"time_last_update_unix\":1768003200,"
                                + "\"rates\":{\"USD\":1.10,\"GBP\":0.85,\"BMD\":1.06509}}",
                        MediaType.APPLICATION_JSON));

        ExchangeRatesResponse response = exchangeRateService.getRates("EUR");

        assertEquals("EUR", response.baseCurrency());
        assertEquals(LocalDate.of(2026, 1, 10), response.rateDate());
        assertEquals(1.10, response.rates().get("USD"));
        assertEquals(1.06509, response.rates().get("BMD"));
        verify(valueOperations).set(
                org.mockito.ArgumentMatchers.eq("exchange-rates:v2:EUR"),
                org.mockito.ArgumentMatchers.contains("\"USD\":1.1"),
                org.mockito.ArgumentMatchers.eq(Duration.ofHours(6)));
        mockServer.verify();
    }

    @Test
    void testGetRatesWithMalformedCacheFetchesFromProvider() {
        when(valueOperations.get("exchange-rates:v2:EUR")).thenReturn("{invalid");
        mockServer.expect(requestTo(
                        "https://open.er-api.com/v6/latest/EUR"))
                .andRespond(withSuccess(
                        "{\"result\":\"success\",\"base_code\":\"EUR\",\"time_last_update_unix\":1768003200,"
                                + "\"rates\":{\"USD\":1.10}}",
                        MediaType.APPLICATION_JSON));

        ExchangeRatesResponse response = exchangeRateService.getRates("EUR");

        assertEquals(1.10, response.rates().get("USD"));
        mockServer.verify();
    }

    @Test
    void testGetRatesWithUnavailableRedisFetchesFromProvider() {
        when(valueOperations.get("exchange-rates:v2:EUR"))
                .thenThrow(new RedisConnectionFailureException("Redis unavailable"));
        mockServer.expect(requestTo(
                        "https://open.er-api.com/v6/latest/EUR"))
                .andRespond(withSuccess(
                        "{\"result\":\"success\",\"base_code\":\"EUR\",\"time_last_update_unix\":1768003200,"
                                + "\"rates\":{\"USD\":1.10}}",
                        MediaType.APPLICATION_JSON));

        ExchangeRatesResponse response = exchangeRateService.getRates("EUR");

        assertEquals(1.10, response.rates().get("USD"));
        mockServer.verify();
    }

    @Test
    void testGetRatesForLegacyBgnSucceeds() {
        when(valueOperations.get("exchange-rates:v2:EUR")).thenReturn(
                "{\"rateDate\":\"2026-01-10\",\"rates\":{\"USD\":1.10,\"GBP\":0.85}}");

        ExchangeRatesResponse response = exchangeRateService.getRates("BGN");

        assertEquals("BGN", response.baseCurrency());
        assertEquals(LocalDate.of(2026, 1, 10), response.rateDate());
        assertTrue(response.rates().containsKey("EUR"));
        assertTrue(response.rates().containsKey("USD"));
        assertTrue(response.rates().containsKey("GBP"));
    }

    @Test
    void testGetRatesWithInvalidCurrencyThrows() {
        InvalidExchangeRequestException exception = assertThrows(
                InvalidExchangeRequestException.class,
                () -> exchangeRateService.getRates("EU"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertEquals("Currency must be a three-letter code", exception.getMessage());
    }

    @Test
    void testGetRatesWithNullCurrencyThrows() {
        InvalidExchangeRequestException exception = assertThrows(
                InvalidExchangeRequestException.class,
                () -> exchangeRateService.getRates(null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertEquals("Currency is required", exception.getMessage());
    }

    @Test
    void testGetRatesWithInvalidProviderDataThrowsBadGateway() {
        mockServer.expect(requestTo(
                        "https://open.er-api.com/v6/latest/EUR"))
                .andRespond(withSuccess(
                        "{\"result\":\"success\",\"base_code\":\"USD\",\"time_last_update_unix\":1768003200,"
                                + "\"rates\":{\"GBP\":0.85}}",
                        MediaType.APPLICATION_JSON));

        ExchangeRateProviderException exception = assertThrows(
                ExchangeRateProviderException.class,
                () -> exchangeRateService.getRates("EUR"));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());
        assertEquals("Exchange rate provider returned invalid data", exception.getMessage());
        mockServer.verify();
    }

    @Test
    void testGetRatesWithUnavailableProviderThrowsServiceUnavailable() {
        mockServer.expect(requestTo(
                        "https://open.er-api.com/v6/latest/EUR"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        ExchangeRateProviderException exception = assertThrows(
                ExchangeRateProviderException.class,
                () -> exchangeRateService.getRates("EUR"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
        assertEquals("Exchange rate provider is unavailable", exception.getMessage());
        mockServer.verify();
    }

    @Test
    void testConvertToBmdSucceedsFromProvider() {
        mockServer.expect(requestTo("https://open.er-api.com/v6/latest/EUR"))
                .andRespond(withSuccess(
                        "{\"result\":\"success\",\"base_code\":\"EUR\",\"time_last_update_unix\":1768003200,"
                                + "\"rates\":{\"BMD\":1.06509}}",
                        MediaType.APPLICATION_JSON));

        CurrencyConversionResponse response = exchangeRateService.convert(
                new BigDecimal("100"), "EUR", "BMD");

        assertEquals(new BigDecimal("106.51"), response.convertedAmount());
        assertEquals(new BigDecimal("1.06509"), response.exchangeRate());
        assertEquals(LocalDate.of(2026, 1, 10), response.rateDate());
        mockServer.verify();
    }

    @Test
    void testConvertToBmdRefreshesLegacyProviderCache() {
        lenient().when(valueOperations.get("exchange-rates:EUR")).thenReturn(
                "{\"rateDate\":\"2026-01-10\",\"rates\":{\"USD\":1.10}}");
        mockServer.expect(requestTo("https://open.er-api.com/v6/latest/EUR"))
                .andRespond(withSuccess(
                        "{\"result\":\"success\",\"base_code\":\"EUR\",\"time_last_update_unix\":1768003200,"
                                + "\"rates\":{\"BMD\":1.06509}}",
                        MediaType.APPLICATION_JSON));

        CurrencyConversionResponse response = exchangeRateService.convert(
                new BigDecimal("100"), "EUR", "BMD");

        assertEquals(new BigDecimal("106.51"), response.convertedAmount());
        mockServer.verify();
    }

    @Test
    void testConvertSameCurrencySucceedsWithoutFetchingRates() {
        CurrencyConversionResponse response = exchangeRateService.convert(
                new BigDecimal("125.50"), " eur ", "EUR");

        assertEquals(new BigDecimal("125.50"), response.amount());
        assertEquals("EUR", response.fromCurrency());
        assertEquals(new BigDecimal("125.50"), response.convertedAmount());
        assertEquals("EUR", response.toCurrency());
        assertEquals(BigDecimal.ONE, response.exchangeRate());
    }

    @Test
    void testConvertSucceedsFromCache() {
        when(valueOperations.get("exchange-rates:v2:EUR")).thenReturn(
                "{\"rateDate\":\"2026-01-10\",\"rates\":{\"USD\":1.10}}");

        CurrencyConversionResponse response = exchangeRateService.convert(
                new BigDecimal("100"), "EUR", "USD");

        assertEquals(new BigDecimal("110.00"), response.convertedAmount());
        assertEquals(new BigDecimal("1.1"), response.exchangeRate());
        assertEquals(LocalDate.of(2026, 1, 10), response.rateDate());
    }

    @Test
    void testConvertFromLegacyBgnSucceeds() {
        when(valueOperations.get("exchange-rates:v2:EUR")).thenReturn(
                "{\"rateDate\":\"2026-01-10\",\"rates\":{\"USD\":1.10}}");

        CurrencyConversionResponse response = exchangeRateService.convert(
                new BigDecimal("195.583"), "BGN", "USD");

        assertEquals(new BigDecimal("110.00"), response.convertedAmount());
        assertEquals("BGN", response.fromCurrency());
        assertEquals("USD", response.toCurrency());
        assertEquals(LocalDate.of(2026, 1, 10), response.rateDate());
    }

    @Test
    void testConvertToLegacyBgnSucceeds() {
        when(valueOperations.get("exchange-rates:v2:EUR")).thenReturn(
                "{\"rateDate\":\"2026-01-10\",\"rates\":{\"USD\":1.10}}");

        CurrencyConversionResponse response = exchangeRateService.convert(
                new BigDecimal("100"), "EUR", "BGN");

        assertEquals(new BigDecimal("195.58"), response.convertedAmount());
        assertEquals(new BigDecimal("1.95583"), response.exchangeRate());
    }

    @Test
    void testConvertWithMissingRateThrows() {
        when(valueOperations.get("exchange-rates:v2:EUR")).thenReturn(
                "{\"rateDate\":\"2026-01-10\",\"rates\":{\"USD\":1.10}}");

        ExchangeRateNotFoundException exception = assertThrows(
                ExchangeRateNotFoundException.class,
                () -> exchangeRateService.convert(
                        new BigDecimal("100"), "EUR", "GBP"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertEquals(
                "No exchange rate available from EUR to GBP",
                exception.getMessage());
    }

    @Test
    void testConvertWithNegativeAmountThrows() {
        InvalidExchangeRequestException exception = assertThrows(
                InvalidExchangeRequestException.class,
                () -> exchangeRateService.convert(
                        new BigDecimal("-1"), "EUR", "USD"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertEquals("amount must be zero or greater", exception.getMessage());
    }

    @Test
    void testConvertWithNullAmountThrows() {
        InvalidExchangeRequestException exception = assertThrows(
                InvalidExchangeRequestException.class,
                () -> exchangeRateService.convert(null, "EUR", "USD"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertEquals("amount must be zero or greater", exception.getMessage());
    }

    @Test
    void testConvertWithInvalidCurrencyThrows() {
        InvalidExchangeRequestException exception = assertThrows(
                InvalidExchangeRequestException.class,
                () -> exchangeRateService.convert(
                        new BigDecimal("100"), "EURO", "USD"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertEquals("Currency must be a three-letter code", exception.getMessage());
    }
}
