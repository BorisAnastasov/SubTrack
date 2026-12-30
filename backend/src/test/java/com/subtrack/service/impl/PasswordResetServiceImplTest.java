package com.subtrack.service.impl;

import com.subtrack.dto.request.ForgotPasswordRequest;
import com.subtrack.dto.request.ResetPasswordRequest;
import com.subtrack.entity.PasswordResetToken;
import com.subtrack.entity.User;
import com.subtrack.exception.auth.AuthException;
import com.subtrack.exception.user.UserNotFoundException;
import com.subtrack.repository.PasswordResetTokenRepository;
import com.subtrack.repository.UserRepository;
import com.subtrack.security.TokenGenerator;
import com.subtrack.service.EmailService;
import com.subtrack.service.RefreshTokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private TokenGenerator tokenGenerator;

    @InjectMocks
    private PasswordResetServiceImpl passwordResetService;

    @Test
    void testForgotPasswordSucceeds() {
        User user = createUser();
        ForgotPasswordRequest request =
                new ForgotPasswordRequest("sample@gmail.com");
        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.of(user));
        when(passwordResetTokenRepository.findByUserId(user.getId()))
                .thenReturn(Optional.empty());
        when(tokenGenerator.generateSafeToken()).thenReturn("reset-token");
        when(tokenGenerator.hashToken("reset-token")).thenReturn("hashed-token");

        passwordResetService.forgotPassword(request);

        ArgumentCaptor<PasswordResetToken> tokenCaptor =
                ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(passwordResetTokenRepository).save(tokenCaptor.capture());
        PasswordResetToken resetToken = tokenCaptor.getValue();
        assertEquals("hashed-token", resetToken.getTokenHash());
        assertEquals(user, resetToken.getUser());
        assertTrue(resetToken.getExpiresAt().isAfter(LocalDateTime.now()));
        verify(emailService).sendPasswordResetEmail(user.getEmail(), "reset-token");
    }

    @Test
    void testForgotPasswordReplacesExistingTokenSucceeds() {
        User user = createUser();
        PasswordResetToken existingToken = new PasswordResetToken();
        existingToken.setUser(user);
        ForgotPasswordRequest request =
                new ForgotPasswordRequest("sample@gmail.com");
        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.of(user));
        when(passwordResetTokenRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(existingToken));
        when(tokenGenerator.generateSafeToken()).thenReturn("new-reset-token");
        when(tokenGenerator.hashToken("new-reset-token")).thenReturn("new-hashed-token");

        passwordResetService.forgotPassword(request);

        verify(passwordResetTokenRepository).delete(existingToken);
        verify(passwordResetTokenRepository).flush();
        verify(passwordResetTokenRepository).save(org.mockito.ArgumentMatchers.any(
                PasswordResetToken.class));
        verify(emailService).sendPasswordResetEmail(user.getEmail(), "new-reset-token");
    }

    @Test
    void testForgotPasswordUserNotFoundThrows() {
        ForgotPasswordRequest request =
                new ForgotPasswordRequest("missing@gmail.com");
        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.empty());

        assertThrows(
                UserNotFoundException.class,
                () -> passwordResetService.forgotPassword(request));

        verify(passwordResetTokenRepository, never())
                .save(org.mockito.ArgumentMatchers.any(PasswordResetToken.class));
        verify(emailService, never()).sendPasswordResetEmail(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void testResetPasswordInvalidTokenThrows() {
        ResetPasswordRequest request =
                new ResetPasswordRequest("invalid-token", "new-password");
        when(tokenGenerator.hashToken(request.token())).thenReturn("hashed-token");
        when(passwordResetTokenRepository.findByTokenHash("hashed-token"))
                .thenReturn(Optional.empty());

        AuthException exception = assertThrows(
                AuthException.class,
                () -> passwordResetService.resetPassword(request));

        assertEquals(
                "Reset password link is invalid or already used",
                exception.getMessage());
        verify(userRepository, never()).save(org.mockito.ArgumentMatchers.any(User.class));
    }

    @Test
    void testResetPasswordExpiredTokenThrows() {
        User user = createUser();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        ResetPasswordRequest request =
                new ResetPasswordRequest("expired-token", "new-password");
        when(tokenGenerator.hashToken(request.token())).thenReturn("hashed-token");
        when(passwordResetTokenRepository.findByTokenHash("hashed-token"))
                .thenReturn(Optional.of(resetToken));

        AuthException exception = assertThrows(
                AuthException.class,
                () -> passwordResetService.resetPassword(request));

        assertEquals(
                "Reset password link has expired",
                exception.getMessage());
        verify(userRepository, never()).save(user);
        verify(passwordResetTokenRepository, never()).delete(resetToken);
    }

    @Test
    void testResetPasswordSucceeds() {
        User user = createUser();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(30));
        ResetPasswordRequest request =
                new ResetPasswordRequest("valid-reset-token", "new-password");
        when(tokenGenerator.hashToken(request.token())).thenReturn("hashed-token");
        when(passwordResetTokenRepository.findByTokenHash("hashed-token"))
                .thenReturn(Optional.of(resetToken));
        when(passwordEncoder.encode(request.password())).thenReturn("encoded-password");

        passwordResetService.resetPassword(request);

        assertEquals("encoded-password", user.getPasswordHash());
        verify(userRepository).save(user);
        verify(passwordResetTokenRepository).delete(resetToken);
        verify(refreshTokenService).deleteByUserId(user.getId());
    }

    private User createUser() {
        User user = new User();
        user.setId(42L);
        user.setEmail("sample@gmail.com");
        user.setPasswordHash("old-password");
        return user;
    }
}
