package com.subtrack.controller;

import com.subtrack.constant.ApiConstants;
import com.subtrack.constant.MessageConstants;
import com.subtrack.dto.request.EmailVerificationRequest;
import com.subtrack.dto.request.ForgotPasswordRequest;
import com.subtrack.dto.request.LoginRequest;
import com.subtrack.dto.request.RefreshTokenRequest;
import com.subtrack.dto.request.RegisterRequest;
import com.subtrack.dto.request.ResendVerificationRequest;
import com.subtrack.dto.request.ResetPasswordRequest;
import com.subtrack.dto.response.AuthResponse;
import com.subtrack.security.CustomUserDetails;
import com.subtrack.security.JwtService;
import com.subtrack.service.AuthService;
import com.subtrack.service.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final JwtService jwtService;

    @PostMapping(ApiConstants.AUTH_REGISTER)
    public ResponseEntity<String> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body("Account created. Check your email for a link to verify your account.");
    }

    @PostMapping(ApiConstants.AUTH_VERIFY_EMAIL)
    public ResponseEntity<String> verifyEmail(@Valid @RequestBody EmailVerificationRequest request) {
        authService.verifyEmail(request.token());
        return ResponseEntity.ok("Email verified. You can now sign in.");
    }

    @PostMapping(ApiConstants.AUTH_RESEND_VERIFICATION)
    public ResponseEntity<String> resendVerificationEmail(
            @Valid @RequestBody ResendVerificationRequest request) {
        authService.resendVerificationEmail(request);
        return ResponseEntity.accepted()
                .body("If this address needs verification, a new link will be sent.");
    }

    @PostMapping(ApiConstants.AUTH_FORGOT_PASSWORD)
    public ResponseEntity<String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.forgotPassword(request);
        return ResponseEntity.accepted()
                .body("If an account exists for this email, a password reset link will be sent.");
    }

    @PostMapping(ApiConstants.AUTH_RESET_PASSWORD)
    public ResponseEntity<String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request);
        return ResponseEntity.ok("Password reset successfully. You can now sign in.");
    }

    @PostMapping(ApiConstants.AUTH_LOGIN)
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return withRefreshCookie(authService.login(request));
    }

    @PostMapping(ApiConstants.AUTH_REFRESH)
    public ResponseEntity<AuthResponse> refresh(HttpServletRequest request) {
        String refreshToken = jwtService.getJwtFromCookies(request, JwtService.REFRESH_COOKIE_NAME);
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    MessageConstants.ERROR_REFRESH_TOKEN_NOT_FOUND
            );
        }
        return withRefreshCookie(authService.refreshToken(new RefreshTokenRequest(refreshToken)));
    }

    @PostMapping(ApiConstants.AUTH_LOGOUT)
    public ResponseEntity<String> logout(@AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails != null) {
            authService.logout(userDetails.getId());
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtService.getCleanCookie(
                        JwtService.REFRESH_COOKIE_NAME, "/api/auth").toString())
                .body(MessageConstants.SUCCESS_LOGOUT);
    }

    private ResponseEntity<AuthResponse> withRefreshCookie(AuthResponse authResponse) {
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        jwtService.generateRefreshCookie(authResponse.getRefreshToken()).toString()
                )
                .body(authResponse);
    }

}