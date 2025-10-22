package com.example.jwtsso.repository;

import com.example.jwtsso.model.UserModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class UserRepositoryJdbc {

    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<UserModel> rowMapper = (rs, rowNum) -> {
        UserModel u = new UserModel();
        // read UUID directly
        u.setId(rs.getObject("id", UUID.class));
        u.setUsername(rs.getString("username"));
        u.setPassword(rs.getString("password"));
        u.setEmail(rs.getString("email"));
        u.setEnabled(rs.getBoolean("enabled"));
        u.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
        return u;
    };

    public UserRepositoryJdbc(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UserModel> findByUsername(String username) {
        var sql = "SELECT * FROM dpai.users WHERE username = ?";
        var list = jdbcTemplate.query(sql, rowMapper, username);
        return list.stream().findFirst();
    }

    public Optional<UserModel> findById(UUID id) {
        var sql = "SELECT * FROM dpai.users WHERE id = ?";
        // pass UUID directly (not id.toString())
        var list = jdbcTemplate.query(sql, rowMapper, id);
        return list.stream().findFirst();
    }

    public int save(UserModel user) {
        var sql = """
                INSERT INTO dpai.users (id, username, password, email, enabled)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (username) DO UPDATE SET password = EXCLUDED.password, email = EXCLUDED.email, enabled = EXCLUDED.enabled
                """;
        UUID id = user.getId() == null ? UUID.randomUUID() : user.getId();
        user.setId(id);
        // pass UUID object for id parameter
        return jdbcTemplate.update(sql, id, user.getUsername(), user.getPassword(), user.getEmail(), user.isEnabled());
    }
    public List<UserModel> findAll() {
        String sql = "SELECT id, username, email, enabled FROM dpai.users";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            UserModel u = new UserModel();
            u.setId(UUID.fromString(rs.getString("id")));
            u.setUsername(rs.getString("username"));
            u.setEmail(rs.getString("email"));
            u.setEnabled(rs.getBoolean("enabled"));
            return u;
        });
    }
}
