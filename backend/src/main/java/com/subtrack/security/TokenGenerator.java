package com.subtrack.security;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Component
public class TokenGenerator {

    private static final int DEFAULT_TOKEN_BYTES = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    public static final int MIN_BYTE_COUNT = 16;

    public String generateSafeToken() {
        byte[] token = new byte[DEFAULT_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(token);
        return BASE64_URL_ENCODER.encodeToString(token);
    }

    public String generateSafeToken(int byteCount) {
        if (byteCount < MIN_BYTE_COUNT) {
            throw new IllegalArgumentException("Token byte length must be at least 16");
        }

        byte[] token = new byte[byteCount];
        SECURE_RANDOM.nextBytes(token);
        return BASE64_URL_ENCODER.encodeToString(token);
    }

    public String hashToken(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token must not be null or blank");
        }

        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
