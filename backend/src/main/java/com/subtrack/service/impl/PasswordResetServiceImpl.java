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
import com.subtrack.service.PasswordResetService;
import com.subtrack.service.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static com.subtrack.constant.MessageConstants.ERROR_RESET_PASSWORD_TOKEN_EXPIRED;
import static com.subtrack.constant.MessageConstants.ERROR_RESET_PASSWORD_TOKEN_INVALID;
import static com.subtrack.constant.MessageConstants.ERROR_USER_EMAIL_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class PasswordResetServiceImpl implements PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final TokenGenerator tokenGenerator;

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(()-> new UserNotFoundException(ERROR_USER_EMAIL_NOT_FOUND + request.email()));

        passwordResetTokenRepository.findByUserId(user.getId())
                .ifPresent(existingToken -> {
                    passwordResetTokenRepository.delete(existingToken);
                    passwordResetTokenRepository.flush();
                });

        String token = tokenGenerator.generateSafeToken();

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setTokenHash(tokenGenerator.hashToken(token));
        resetToken.setUser(user);
        resetToken.setExpiresAt(LocalDateTime.now().plusHours(1));
        passwordResetTokenRepository.save(resetToken);

        emailService.sendPasswordResetEmail(user.getEmail(), token);
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByTokenHash(tokenGenerator.hashToken(request.token()))
                .orElseThrow(() -> new AuthException(
                        HttpStatus.BAD_REQUEST,
                        ERROR_RESET_PASSWORD_TOKEN_INVALID));
        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new AuthException(
                    HttpStatus.BAD_REQUEST,
                    ERROR_RESET_PASSWORD_TOKEN_EXPIRED);
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);
        passwordResetTokenRepository.delete(resetToken);
        refreshTokenService.deleteByUserId(user.getId());
    }
}
