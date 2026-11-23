package com.subtrack.service.impl;

import com.subtrack.dto.request.ForgotPasswordRequest;
import com.subtrack.dto.request.ResetPasswordRequest;
import com.subtrack.entity.PasswordResetToken;
import com.subtrack.entity.User;
import com.subtrack.repository.PasswordResetTokenRepository;
import com.subtrack.repository.UserRepository;
import com.subtrack.service.EmailService;
import com.subtrack.service.PasswordResetService;
import com.subtrack.service.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class PasswordResetServiceImpl implements PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmail(request.email()).ifPresent(user -> {
            passwordResetTokenRepository.findByUserId(user.getId())
                    .ifPresent(existingToken -> {
                        passwordResetTokenRepository.delete(existingToken);
                        passwordResetTokenRepository.flush();
                    });

            byte[] randomToken = new byte[32];
            new SecureRandom().nextBytes(randomToken);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomToken);

            PasswordResetToken resetToken = new PasswordResetToken();
            resetToken.setTokenHash(hashToken(token));
            resetToken.setUser(user);
            resetToken.setExpiresAt(LocalDateTime.now().plusHours(1));
            passwordResetTokenRepository.save(resetToken);

            emailService.sendPasswordResetEmail(user.getEmail(), token);
        });
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(hashToken(request.token()))
                .orElseThrow(() -> new IllegalArgumentException("Password reset link is invalid or already used"));
        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Password reset link has expired");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);
        passwordResetTokenRepository.delete(resetToken);
        refreshTokenService.deleteByUserId(user.getId());
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        } catch (NullPointerException exception) {
            throw new IllegalStateException("Algorithm is null.", exception);
        }
    }

}
