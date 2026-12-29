package com.subtrack.service;

import com.subtrack.entity.RefreshToken;
import com.subtrack.entity.User;

import java.util.Optional;

public interface RefreshTokenService {
    String createRefreshToken(User user);

    RefreshToken verifyExpiration(RefreshToken token);

    Optional<RefreshToken> findByToken(String token);

    void deleteByUserId(Long userId);
}