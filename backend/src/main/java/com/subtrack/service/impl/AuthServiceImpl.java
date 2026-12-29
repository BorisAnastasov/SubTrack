package com.subtrack.service.impl;

import com.subtrack.constant.MessageConstants;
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
import com.subtrack.security.CustomUserDetails;
import com.subtrack.security.JwtService;
import com.subtrack.security.TokenGenerator;
import com.subtrack.service.AuthService;
import com.subtrack.service.EmailService;
import com.subtrack.service.RefreshTokenService;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    public static final int HOURS_IN_DAY = 24;
    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository verificationTokenRepository;
    private final RoleRepository roleRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;
    private final TokenGenerator tokenGenerator;

    @Override
    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyTakenException(request.email() + " is already taken.");
        }

        Role userRole = roleRepository.findByName(RoleConstants.ROLE_USER)
                .orElseThrow(() -> new RoleNotFoundException(MessageConstants.ERROR_ROLE_NOT_FOUND));

        User user = new User();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRoles(new HashSet<>(Set.of(userRole)));
        user.setPremium(false);
        user.setVerified(false);
        user.setPreferredCurrency("EUR");

        User savedUser = userRepository.save(user);

        sendVerificationEmail(savedUser);
    }

    @Override
    @Transactional
    public void verifyEmail(String token) {
        EmailVerificationToken verificationToken = verificationTokenRepository
                .findByTokenHash(tokenGenerator.hashToken(token))
                .orElseThrow(() -> new AuthException(
                        HttpStatus.BAD_REQUEST,
                        MessageConstants.ERROR_VERIFICATION_TOKEN_INVALID));
        if (verificationToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new AuthException(
                    HttpStatus.BAD_REQUEST,
                    MessageConstants.ERROR_VERIFICATION_TOKEN_EXPIRED);
        }

        User user = verificationToken.getUser();
        user.setVerified(true);
        userRepository.save(user);
        verificationTokenRepository.delete(verificationToken);
    }

    @Override
    @Transactional
    public void resendVerificationEmail(ResendVerificationRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new UserNotFoundException(
                        MessageConstants.ERROR_USER_EMAIL_NOT_FOUND + request.email()));

        if (user.isVerified()) {
            throw new AuthException(
                    HttpStatus.CONFLICT, MessageConstants.ERROR_USER_ALREADY_VERIFIED);
        }

        verificationTokenRepository.findByUserId(user.getId())
                .ifPresent(existingToken -> {
                    verificationTokenRepository.delete(existingToken);
                    verificationTokenRepository.flush();
                });

        sendVerificationEmail(user);
    }

    private void sendVerificationEmail(User user) {
        String token = tokenGenerator.generateSafeToken();

        EmailVerificationToken verificationToken = new EmailVerificationToken();
        verificationToken.setTokenHash(tokenGenerator.hashToken(token));
        verificationToken.setUser(user);
        verificationToken.setExpiresAt(LocalDateTime.now().plusHours(HOURS_IN_DAY));
        verificationTokenRepository.save(verificationToken);

        emailService.sendVerificationEmail(user.getEmail(), token);
    }

    @NonNull
    private AuthResponse getAuthResponse(User savedUser) {
        CustomUserDetails userDetails = new CustomUserDetails(savedUser);
        String accessToken = jwtService.generateAccessToken(userDetails);
        String token = refreshTokenService.createRefreshToken(savedUser);
        List<String> roles = savedUser.getRoles().stream().map(Role::getName).toList();

        return new AuthResponse(accessToken, token, savedUser.getId(),
                savedUser.getEmail(), savedUser.isPremium(), savedUser.getPreferredCurrency(),
                savedUser.isNightThemeEnabled(), savedUser.isEmailReminderEnabled(),
                savedUser.getReminderDaysBefore(), roles);
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        User existingUser = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new AuthException(
                        HttpStatus.UNAUTHORIZED, MessageConstants.ERROR_INVALID_CREDENTIALS));
        if (!existingUser.isVerified()) {
            if (verificationTokenRepository.existsByUserId(existingUser.getId())) {
                throw new AuthException(
                        HttpStatus.FORBIDDEN, MessageConstants.ERROR_EMAIL_NOT_VERIFIED);
            }
            existingUser.setVerified(true);
            userRepository.save(existingUser);
        }

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        return getAuthResponse(existingUser);
    }

    @Override
    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        return refreshTokenService.findByToken(request.refreshToken())
                .map(refreshTokenService::verifyExpiration)
                .map(RefreshToken::getUser)
                .map(user -> {
                    CustomUserDetails userDetails = new CustomUserDetails(user);
                    String accessToken = jwtService.generateAccessToken(userDetails);
                    List<String> roles = user.getRoles().stream().map(Role::getName).toList();
                    return new AuthResponse(accessToken, request.refreshToken(), user.getId(),
                            user.getEmail(), user.isPremium(), user.getPreferredCurrency(),
                            user.isNightThemeEnabled(), user.isEmailReminderEnabled(),
                            user.getReminderDaysBefore(), roles);
                })
                .orElseThrow(() -> new AuthException(
                        HttpStatus.UNAUTHORIZED,
                        MessageConstants.ERROR_REFRESH_TOKEN_NOT_FOUND));
    }

    @Override
    @Transactional
    public void logout(Long userId) {
        refreshTokenService.deleteByUserId(userId);
    }
}