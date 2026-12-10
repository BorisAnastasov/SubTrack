package com.subtrack.dto.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AuthResponseTest {

    @Test
    void doesNotSerializeRefreshToken() {
        AuthResponse response = new AuthResponse(
                "access-token",
                "refresh-token",
                42L,
                "user@example.com",
                false,
                "EUR",
                false,
                List.of("ROLE_USER")
        );

        JsonNode json = new ObjectMapper().valueToTree(response);

        assertEquals("access-token", json.get("accessToken").asText());
        assertFalse(json.has("refreshToken"));
    }
}
