package com.subtrack.controller;

import com.subtrack.constant.MessageConstants;
import com.subtrack.exception.auth.AuthException;
import com.subtrack.security.JwtService;
import com.subtrack.service.AuthService;
import com.subtrack.service.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private PasswordResetService passwordResetService;

    @Mock
    private JwtService jwtService;

    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private AuthController authController;

    @Test
    void refreshWithoutCookieThrowsUnauthorizedAuthException() {
        AuthException exception = assertThrows(
                AuthException.class,
                () -> authController.refresh(request)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        assertEquals(MessageConstants.ERROR_REFRESH_TOKEN_NOT_FOUND, exception.getMessage());
    }
}
