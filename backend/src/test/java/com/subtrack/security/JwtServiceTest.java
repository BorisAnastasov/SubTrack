package com.subtrack.security;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private JwtService jwtService;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(
                jwtService,
                "secretKey",
                Base64.getEncoder().encodeToString("01234567890123456789012345678901".getBytes()));
        ReflectionTestUtils.setField(jwtService, "jwtAccessExpiration", 3600000L);
        ReflectionTestUtils.setField(jwtService, "jwtRefreshExpiration", 604800000L);
        ReflectionTestUtils.setField(jwtService, "jwtCookieSecure", false);
        userDetails = org.springframework.security.core.userdetails.User
                .withUsername("person@example.com")
                .password("password")
                .authorities("ROLE_USER")
                .build();
    }

    @Test
    void testGenerateAccessTokenAndExtractUsernameSucceeds() {
        String token = jwtService.generateAccessToken(userDetails);

        assertEquals("person@example.com", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, userDetails));
    }

    @Test
    void testIsTokenValidWithWrongUserThrowsFalse() {
        String token = jwtService.generateAccessToken(userDetails);
        UserDetails anotherUser = org.springframework.security.core.userdetails.User
                .withUsername("other@example.com")
                .password("password")
                .authorities("ROLE_USER")
                .build();

        assertFalse(jwtService.isTokenValid(token, anotherUser));
    }

    @Test
    void testGenerateRefreshCookieSucceeds() {
        ResponseCookie cookie = jwtService.generateRefreshCookie("refresh-token");

        assertEquals(JwtService.REFRESH_COOKIE_NAME, cookie.getName());
        assertEquals("refresh-token", cookie.getValue());
        assertTrue(cookie.isHttpOnly());
        assertFalse(cookie.isSecure());
        assertTrue(cookie.getPath().contains("/api/auth"));
    }

    @Test
    void testGetCleanCookieSucceeds() {
        ResponseCookie cookie = jwtService.getCleanCookie(
                JwtService.ACCESS_COOKIE_NAME, "/");

        assertEquals(JwtService.ACCESS_COOKIE_NAME, cookie.getName());
        assertEquals("", cookie.getValue());
        assertEquals(0, cookie.getMaxAge().getSeconds());
    }

    @Test
    void testGetJwtFromCookiesSucceeds() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(
                JwtService.ACCESS_COOKIE_NAME,
                "access-token"));

        assertEquals(
                "access-token",
                jwtService.getJwtFromCookies(
                        request,
                        JwtService.ACCESS_COOKIE_NAME));
    }

    @Test
    void testGetJwtFromCookiesWithMissingCookieReturnsNull() {
        MockHttpServletRequest request = new MockHttpServletRequest();

        assertNull(jwtService.getJwtFromCookies(
                request,
                JwtService.ACCESS_COOKIE_NAME));
    }
}
