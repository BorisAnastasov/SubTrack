package com.subtrack.service.impl;

import com.subtrack.constant.MessageConstants;
import com.subtrack.entity.RefreshToken;
import com.subtrack.entity.User;
import com.subtrack.exception.auth.AuthException;
import com.subtrack.repository.RefreshTokenRepository;
import com.subtrack.security.TokenGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceImplTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private TokenGenerator tokenGenerator;

    @InjectMocks
    private RefreshTokenServiceImpl refreshTokenService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                refreshTokenService,
                "refreshTokenDurationMs",
                604800000L);
    }

    @Test
    void testCreateRefreshTokenSucceeds() {
        User user = createUser();
        when(refreshTokenRepository.findByUserId(user.getId()))
                .thenReturn(Optional.empty());
        when(tokenGenerator.generateSafeToken()).thenReturn("refresh-token");
        when(tokenGenerator.hashToken("refresh-token")).thenReturn("hashed-token");

        String token = refreshTokenService.createRefreshToken(user);

        assertEquals("refresh-token", token);
        ArgumentCaptor<RefreshToken> tokenCaptor =
                ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        RefreshToken refreshToken = tokenCaptor.getValue();
        assertEquals("hashed-token", refreshToken.getTokenHash());
        assertEquals(user, refreshToken.getUser());
        assertTrue(refreshToken.getExpiryDate().isAfter(Instant.now()));
    }

    @Test
    void testCreateRefreshTokenReplacesExistingTokenSucceeds() {
        User user = createUser();
        RefreshToken existingToken = new RefreshToken();
        existingToken.setUser(user);
        when(refreshTokenRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(existingToken));
        when(tokenGenerator.generateSafeToken()).thenReturn("new-refresh-token");
        when(tokenGenerator.hashToken("new-refresh-token"))
                .thenReturn("new-hashed-token");

        String token = refreshTokenService.createRefreshToken(user);

        assertEquals("new-refresh-token", token);
        verify(refreshTokenRepository).delete(existingToken);
        verify(refreshTokenRepository).flush();
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void testVerifyExpirationWithValidTokenSucceeds() {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setExpiryDate(Instant.now().plusSeconds(60));

        RefreshToken verifiedToken =
                refreshTokenService.verifyExpiration(refreshToken);

        assertEquals(refreshToken, verifiedToken);
        verify(refreshTokenRepository, never()).delete(any(RefreshToken.class));
    }

    @Test
    void testVerifyExpirationWithExpiredTokenThrows() {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setExpiryDate(Instant.now().minusSeconds(60));

        AuthException exception = assertThrows(
                AuthException.class,
                () -> refreshTokenService.verifyExpiration(refreshToken));

        assertEquals(
                MessageConstants.ERROR_REFRESH_TOKEN_EXPIRED,
                exception.getMessage());
        verify(refreshTokenRepository).delete(refreshToken);
    }

    @Test
    void testFindByTokenSucceeds() {
        RefreshToken refreshToken = new RefreshToken();
        when(tokenGenerator.hashToken("refresh-token")).thenReturn("hashed-token");
        when(refreshTokenRepository.findByTokenHash("hashed-token"))
                .thenReturn(Optional.of(refreshToken));

        Optional<RefreshToken> result =
                refreshTokenService.findByToken("refresh-token");

        assertTrue(result.isPresent());
        assertEquals(refreshToken, result.orElseThrow());
    }

    @Test
    void testFindByTokenDoesNotExistReturnsEmpty() {
        when(tokenGenerator.hashToken("missing-token")).thenReturn("hashed-token");
        when(refreshTokenRepository.findByTokenHash("hashed-token"))
                .thenReturn(Optional.empty());

        Optional<RefreshToken> result =
                refreshTokenService.findByToken("missing-token");

        assertTrue(result.isEmpty());
    }

    @Test
    void testDeleteByUserIdSucceeds() {
        refreshTokenService.deleteByUserId(42L);

        verify(refreshTokenRepository).deleteByUserId(42L);
    }

    private User createUser() {
        User user = new User();
        user.setId(42L);
        user.setEmail("sample@gmail.com");
        return user;
    }
}
