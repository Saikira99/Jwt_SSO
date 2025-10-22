package com.example.jwtsso.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class RefreshTokenRepositoryJdbc {

    private final JdbcTemplate jdbcTemplate;

    public RefreshTokenRepositoryJdbc(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Save refresh token. NOTE: pass a java.util.UUID for userId (not userId.toString()).
     */
    public void save(String token, UUID userId, OffsetDateTime expiresAt) {
        var sql = "INSERT INTO dpai.refresh_tokens (token, user_id, expires_at) VALUES (?, ?, ?)";
        // pass userId as UUID so the Postgres driver binds it as the proper type
        jdbcTemplate.update(sql, token, userId, expiresAt);
    }

    /**
     * Find user id by token (only non-expired tokens).
     * Returns Optional<UUID>.
     */
    public Optional<UUID> findUserIdByToken(String token) {
        var sql = "SELECT user_id FROM dpai.refresh_tokens WHERE token = ? AND expires_at > now()";
        List<String> list = jdbcTemplate.queryForList(sql, new Object[]{token}, String.class);
        if (list.isEmpty()) return Optional.empty();
        return Optional.of(UUID.fromString(list.get(0)));
    }

    public void delete(String token) {
        var sql = "DELETE FROM dpai.refresh_tokens WHERE token = ?";
        jdbcTemplate.update(sql, token);
    }

    public void deleteByUserId(UUID userId) {
        var sql = "DELETE FROM dpai.refresh_tokens WHERE user_id = ?";
        jdbcTemplate.update(sql, userId);
    }
}
