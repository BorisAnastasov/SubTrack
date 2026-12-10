package com.subtrack.service.impl;

import com.subtrack.entity.RefreshToken;
import com.subtrack.entity.User;
import com.subtrack.repository.RefreshTokenRepository;
import com.subtrack.security.TokenGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceImplTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private TokenGenerator tokenGenerator;

    @InjectMocks
    private RefreshTokenServiceImpl service;

    @Test
    void replacesExistingTokenBeforeSavingRotatedToken() {
        User user = new User();
        user.setId(42L);
        RefreshToken existingToken = new RefreshToken();
        existingToken.setTokenHash("old-token-hash");
        existingToken.setUser(user);
        existingToken.setExpiryDate(Instant.now().plusSeconds(60));
        when(refreshTokenRepository.findByUserId(user.getId())).thenReturn(Optional.of(existingToken));

        String rawToken = service.createRefreshToken(user);

        InOrder repositoryOrder = inOrder(refreshTokenRepository);
        repositoryOrder.verify(refreshTokenRepository).delete(existingToken);
        repositoryOrder.verify(refreshTokenRepository).flush();
        ArgumentCaptor<RefreshToken> savedToken = ArgumentCaptor.forClass(RefreshToken.class);
        repositoryOrder.verify(refreshTokenRepository).save(savedToken.capture());

        assertNotNull(rawToken);
        assertNotSame(existingToken, savedToken.getValue());
        assertEquals("old-token-hash", existingToken.getTokenHash());
        assertNotEquals(existingToken.getTokenHash(), savedToken.getValue().getTokenHash());
        assertEquals(user, savedToken.getValue().getUser());
        assertNotNull(savedToken.getValue().getExpiryDate());
        verify(refreshTokenRepository).findByUserId(user.getId());
    }

    @Test
    void testVerifyExpirationAfterThrows() {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setExpiryDate(Instant.now().minus(Duration.ofDays(2)));
        assertThrows(IllegalArgumentException.class, ()->service.verifyExpiration(refreshToken)
                ,"Verify Expiration of a refresh token with after date should throw IllegalArgumentException.");
    }





}
