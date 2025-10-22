package com.example.jwtsso.repository;

import com.example.jwtsso.model.UserModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class UserRoleRepositoryJdbc {

    private final JdbcTemplate jdbcTemplate;

    public UserRoleRepositoryJdbc(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void addRoleToUser(UUID userId, String roleName) {
        var sql = "INSERT INTO dpai.user_roles (user_id, role_name) VALUES (?, ?) ON CONFLICT DO NOTHING";
        jdbcTemplate.update(sql, userId.toString(), roleName);
    }

    public List<String> findRolesByUserId(UUID userId) {
        var sql = "SELECT role_name FROM dpai.user_roles WHERE user_id = ?";
        return jdbcTemplate.queryForList(sql, new Object[]{userId.toString()}, String.class);
    }

    public List<String> findRolesByUsername(String username) {
        var sql = """
                SELECT ur.role_name
                  FROM dpai.user_roles ur
                  JOIN dpai.users u ON u.id = ur.user_id
                 WHERE u.username = ?
                """;
        return jdbcTemplate.queryForList(sql, new Object[]{username}, String.class);
    }

}
