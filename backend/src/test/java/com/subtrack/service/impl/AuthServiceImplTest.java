package com.subtrack.service.impl;

import com.subtrack.constant.RoleConstants;
import com.subtrack.dto.request.LoginRequest;
import com.subtrack.dto.request.RefreshTokenRequest;
import com.subtrack.dto.request.RegisterRequest;
import com.subtrack.dto.request.ResendVerificationRequest;
import com.subtrack.dto.response.AuthResponse;
import com.subtrack.entity.EmailVerificationToken;
import com.subtrack.entity.RefreshToken;
import com.subtrack.entity.Role;
import com.subtrack.entity.User;
import com.subtrack.exception.auth.AuthException;
import com.subtrack.exception.role.RoleNotFoundException;
import com.subtrack.exception.user.EmailAlreadyTakenException;
import com.subtrack.exception.user.UserNotFoundException;
import com.subtrack.repository.EmailVerificationTokenRepository;
import com.subtrack.repository.RoleRepository;
import com.subtrack.repository.UserRepository;
import com.subtrack.security.JwtService;
import com.subtrack.security.TokenGenerator;
import com.subtrack.service.EmailService;
import com.subtrack.service.RefreshTokenService;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailVerificationTokenRepository verificationTokenRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private TokenGenerator tokenGenerator;

    @InjectMocks
    private AuthServiceImpl authService;

    private Role userRole;

    @BeforeEach
    void setUp() {
        userRole = new Role(1L, RoleConstants.ROLE_USER);
    }

    @Test
    void testRegisterEmailIsAlreadyTakenThrows() {
        String email = "sample@gmail.com";
        RegisterRequest request = new RegisterRequest(email, "password123");
        when(userRepository.existsByEmail(email)).thenReturn(true);

        assertThrows(EmailAlreadyTakenException.class,
                () -> authService.register(request));
    }

    @Test
    void testRegister() {
        String email = "sample@gmail.com";
        String token = "verification-token";
        RegisterRequest request = new RegisterRequest(email, "password123");
        when(userRepository.existsByEmail(email)).thenReturn(false);
        when(roleRepository.findByName(RoleConstants.ROLE_USER)).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode(request.password())).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(tokenGenerator.generateSafeToken()).thenReturn(token);
        when(tokenGenerator.hashToken(token)).thenReturn("hashed-token");

        authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals(email, userCaptor.getValue().getEmail());
        assertEquals("encoded-password", userCaptor.getValue().getPasswordHash());
        assertFalse(userCaptor.getValue().isVerified());
        assertEquals("EUR", userCaptor.getValue().getPreferredCurrency());

        ArgumentCaptor<EmailVerificationToken> tokenCaptor =
                ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(verificationTokenRepository).save(tokenCaptor.capture());
        assertEquals("hashed-token", tokenCaptor.getValue().getTokenHash());
        assertEquals(userCaptor.getValue(), tokenCaptor.getValue().getUser());
        assertTrue(tokenCaptor.getValue().getExpiresAt().isAfter(LocalDateTime.now()));
        verify(emailService).sendVerificationEmail(email, token);
    }

    @Test
    void testRegisterUserRoleMissingThrows() {
        RegisterRequest request = new RegisterRequest("sample@gmail.com", "password123");
        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(roleRepository.findByName(RoleConstants.ROLE_USER)).thenReturn(Optional.empty());

        assertThrows(RoleNotFoundException.class,
                () -> authService.register(request),
                "Register with non existing role should throw RoleNotFoundException.");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void testVerifyEmailTokenDoesNotExistThrows() {
        when(tokenGenerator.hashToken("invalid-token")).thenReturn("hashed-token");
        when(verificationTokenRepository.findByTokenHash("hashed-token")).thenReturn(Optional.empty());

        assertThrows(AuthException.class, () -> authService.verifyEmail("invalid-token"));
    }

    @Test
    void testVerifyEmailTokenIsExpiredThrows() {
        EmailVerificationToken token = new EmailVerificationToken();
        token.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(tokenGenerator.hashToken("expired-token")).thenReturn("hashed-token");
        when(verificationTokenRepository.findByTokenHash("hashed-token")).thenReturn(Optional.of(token));

        assertThrows(AuthException.class, () -> authService.verifyEmail("expired-token"));

        verify(verificationTokenRepository, never()).delete(token);
    }

    @Test
    void testVerifyEmailSucceeds() {
        User user = createUser(true);
        EmailVerificationToken token = new EmailVerificationToken();
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now().plusMinutes(1));
        when(tokenGenerator.hashToken("valid-token")).thenReturn("hashed-token");
        when(verificationTokenRepository.findByTokenHash("hashed-token")).thenReturn(Optional.of(token));

        authService.verifyEmail("valid-token");

        assertTrue(user.isVerified());
        verify(userRepository).save(user);
        verify(verificationTokenRepository).delete(token);
    }

    @Test
    void testResendVerificationEmailUserDoesNotExistThrows() {
        ResendVerificationRequest request = new ResendVerificationRequest("missing@gmail.com");
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> authService.resendVerificationEmail(request));
    }

    @Test
    void testResendVerificationEmailUserAlreadyVerifiedThrows() {
        User user = createUser(true);
        user.setVerified(true);
        ResendVerificationRequest request = new ResendVerificationRequest(user.getEmail());
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user));

        assertThrows(AuthException.class, () -> authService.resendVerificationEmail(request));

        verify(emailService, never()).sendVerificationEmail(any(), any());
    }

    @Test
    void testResendVerificationEmailSucceeds() {
        User user = createUser(false);
        ResendVerificationRequest request = new ResendVerificationRequest(user.getEmail());
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user));
        when(verificationTokenRepository.findByUserId(user.getId())).thenReturn(Optional.empty());
        when(tokenGenerator.generateSafeToken()).thenReturn("new-token");
        when(tokenGenerator.hashToken("new-token")).thenReturn("hashed-token");

        authService.resendVerificationEmail(request);

        verify(verificationTokenRepository).save(any());
        verify(emailService).sendVerificationEmail(user.getEmail(), "new-token");
    }

    @Test
    void testLoginUserDoesNotExistThrows() {
        LoginRequest request = new LoginRequest("missing@gmail.com", "password123");
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.empty());

        assertThrows(AuthException.class, () -> authService.login(request));
    }

    @Test
    void testLoginWhenUnverifiedUserThrows() {
        User user = createUser(false);
        LoginRequest request = new LoginRequest(user.getEmail(), "password123");
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user));
        when(verificationTokenRepository.existsByUserId(user.getId())).thenReturn(true);

        assertThrows(AuthException.class, () -> authService.login(request));

        verify(authenticationManager, never()).authenticate(any());
    }

    @Test
    void testLoginSucceeds() {
        User user = createUser(true);
        LoginRequest request = new LoginRequest(user.getEmail(), "password123");
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(any())).thenReturn("access-token");
        when(refreshTokenService.createRefreshToken(user)).thenReturn("refresh-token");

        AuthResponse response = authService.login(request);

        assertEquals("access-token", response.getAccessToken());
        assertEquals(user.getId(), response.getId());
        assertEquals(List.of(RoleConstants.ROLE_USER), response.getRoles());
        verify(authenticationManager).authenticate(any());
    }

    @Test
    void testRefreshTokenSucceeds() {
        User user = createUser(true);
        RefreshToken refreshToken = new RefreshToken("stored-token", user, Instant.now().plusSeconds(60));
        RefreshTokenRequest request = new RefreshTokenRequest("stored-token");
        when(refreshTokenService.findByToken(request.refreshToken())).thenReturn(Optional.of(refreshToken));
        when(refreshTokenService.verifyExpiration(refreshToken)).thenReturn(refreshToken);
        when(jwtService.generateAccessToken(any())).thenReturn("access-token");

        AuthResponse response = authService.refreshToken(request);

        assertEquals("access-token", response.getAccessToken());
        assertEquals(request.refreshToken(), response.getRefreshToken());
        assertEquals(List.of(RoleConstants.ROLE_USER), response.getRoles());
    }

    @Test
    void testRefreshTokenDoesNotExistThrows() {
        RefreshTokenRequest request = new RefreshTokenRequest("missing-token");
        when(refreshTokenService.findByToken(request.refreshToken())).thenReturn(Optional.empty());

        assertThrows(AuthException.class, () -> authService.refreshToken(request));
    }

    @Test
    void testLogoutSucceeds() {
        authService.logout(42L);

        verify(refreshTokenService).deleteByUserId(42L);
    }

    private User createUser(boolean verified) {
        User user = new User();
        user.setId(42L);
        user.setEmail("sample@gmail.com");
        user.setPasswordHash("encoded-password");
        user.setVerified(verified);
        user.setRoles(new HashSet<>(Set.of(userRole)));
        return user;
    }
}
