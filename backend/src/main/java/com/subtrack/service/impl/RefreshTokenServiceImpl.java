package com.subtrack.service.impl;

import com.subtrack.constant.MessageConstants;
import com.subtrack.entity.RefreshToken;
import com.subtrack.entity.User;
import com.subtrack.exception.auth.AuthException;
import com.subtrack.repository.RefreshTokenRepository;
import com.subtrack.security.TokenGenerator;
import com.subtrack.service.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    @Value("${jwt.refresh-expiration-ms:604800000}")
    private Long refreshTokenDurationMs;

    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenGenerator tokenGenerator;

    @Override
    @Transactional
    public String createRefreshToken(User user) {
        refreshTokenRepository.findByUserId(user.getId()).ifPresent(existingToken -> {
            refreshTokenRepository.delete(existingToken);
            refreshTokenRepository.flush();
        });

        String token = tokenGenerator.generateSafeToken();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshTokenDurationMs));
        refreshToken.setTokenHash(tokenGenerator.hashToken(token));

        refreshTokenRepository.save(refreshToken);

        return token;
    }

    @Override
    public RefreshToken verifyExpiration(RefreshToken token) {
        if (token.getExpiryDate().isBefore(Instant.now())) {
            refreshTokenRepository.delete(token);
            throw new AuthException(
                    HttpStatus.UNAUTHORIZED, MessageConstants.ERROR_REFRESH_TOKEN_EXPIRED);
        }
        return token;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByTokenHash(tokenGenerator.hashToken(token));
    }

    @Override
    @Transactional
    public void deleteByUserId(Long userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }
}