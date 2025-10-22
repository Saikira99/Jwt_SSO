package com.example.jwtsso.service;

import com.example.jwtsso.repository.RefreshTokenRepositoryJdbc;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepositoryJdbc refreshTokenRepositoryJdbc;
    private final long refreshTokenValiditySeconds;

    public RefreshTokenService(RefreshTokenRepositoryJdbc refreshTokenRepositoryJdbc,
                               @Value("${jwt.refresh-token-validity-seconds}") long refreshTokenValiditySeconds) {
        this.refreshTokenRepositoryJdbc = refreshTokenRepositoryJdbc;
        this.refreshTokenValiditySeconds = refreshTokenValiditySeconds;
    }

    public String createAndStoreRefreshToken(String username, UUID userId) {
        String token = java.util.UUID.randomUUID().toString() + "." + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(username.getBytes());
        OffsetDateTime expiresAt = OffsetDateTime.now(ZoneOffset.UTC).plusSeconds(refreshTokenValiditySeconds);
        refreshTokenRepositoryJdbc.save(token, userId, expiresAt);
        return token;
    }

    public Optional<UUID> validateRefreshToken(String token) {
        return refreshTokenRepositoryJdbc.findUserIdByToken(token);
    }

    public void revoke(String token) {
        refreshTokenRepositoryJdbc.delete(token);
    }

    public void revokeAllForUser(UUID userId) {
        refreshTokenRepositoryJdbc.deleteByUserId(userId);
    }
}
