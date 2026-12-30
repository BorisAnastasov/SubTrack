package com.subtrack.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record AdminUserResponse(
        Long id,
        String email,
        boolean premium,
        boolean verified,
        LocalDateTime createdAt,
        List<String> roles
) { }
