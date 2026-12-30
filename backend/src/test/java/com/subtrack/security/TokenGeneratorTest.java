package com.subtrack.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenGeneratorTest {

    private final TokenGenerator tokenGenerator = new TokenGenerator();

    @Test
    void testGenerateSafeTokenSucceeds() {
        String token = tokenGenerator.generateSafeToken();

        assertTrue(token.length() >= 43);
        assertNotEquals(token, tokenGenerator.generateSafeToken());
    }

    @Test
    void testGenerateSafeTokenWithByteCountSucceeds() {
        String token = tokenGenerator.generateSafeToken(32);

        assertTrue(token.length() >= 43);
    }

    @Test
    void testGenerateSafeTokenWithInvalidByteCountThrows() {
        assertThrows(
                IllegalArgumentException.class,
                () -> tokenGenerator.generateSafeToken(15));
    }

    @Test
    void testHashTokenSucceeds() {
        String hash = tokenGenerator.hashToken("reset-token");

        assertEquals(64, hash.length());
        assertEquals(hash, tokenGenerator.hashToken("reset-token"));
    }

    @Test
    void testHashTokenWithBlankTokenThrows() {
        assertThrows(
                IllegalArgumentException.class,
                () -> tokenGenerator.hashToken(" "));
    }
}
