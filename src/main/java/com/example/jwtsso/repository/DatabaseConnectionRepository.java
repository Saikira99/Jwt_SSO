package com.example.jwtsso.repository;

import com.example.jwtsso.model.DatabaseConnectionModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class DatabaseConnectionRepository {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConnectionRepository.class);

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<DatabaseConnectionModel> rowMapper = (rs, rn) -> {
        DatabaseConnectionModel conn = new DatabaseConnectionModel();
        conn.setId(rs.getObject("id", UUID.class));
        conn.setName(rs.getString("name"));
        conn.setDescription(rs.getString("description"));
        conn.setDbType(rs.getString("db_type"));
        conn.setHost(rs.getString("host"));
        conn.setPort(rs.getInt("port"));
        conn.setDatabase(rs.getString("database"));
        conn.setUsername(rs.getString("username"));
        conn.setPassword(rs.getString("password"));
        conn.setJdbcUrl(rs.getString("jdbc_url"));
        conn.setProjectId(rs.getObject("project_id", UUID.class));
        conn.setCreatedBy(rs.getObject("created_by", UUID.class));
        conn.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
        conn.setUpdatedAt(rs.getObject("updated_at", java.time.OffsetDateTime.class));
        conn.setActive(rs.getBoolean("active"));
        return conn;
    };

    public DatabaseConnectionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public DatabaseConnectionModel save(DatabaseConnectionModel connection) {
        var sql = """
                INSERT INTO dpai.database_connections 
                (id, name, description, db_type, host, port, database, username, password, jdbc_url, project_id, created_by, active)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id, name, description, db_type, host, port, database, username, password, jdbc_url, 
                          project_id, created_by, created_at, updated_at, active
                """;
        UUID id = connection.getId() == null ? UUID.randomUUID() : connection.getId();
        try {
            log.debug("Saving database connection: name='{}'", connection.getName());
            return jdbcTemplate.queryForObject(
                    sql,
                    rowMapper,
                    id, connection.getName(), connection.getDescription(), connection.getDbType(),
                    connection.getHost(), connection.getPort(), connection.getDatabase(),
                    connection.getUsername(), connection.getPassword(), connection.getJdbcUrl(),
                    connection.getProjectId(), connection.getCreatedBy(),
                    connection.getActive() != null ? connection.getActive() : true
            );
        } catch (DataAccessException dae) {
            log.error("Error saving database connection: {}", dae.getMessage(), dae);
            throw dae;
        }
    }

    public Optional<DatabaseConnectionModel> findById(UUID id) {
        var sql = """
                SELECT id, name, description, db_type, host, port, database, username, password, jdbc_url, 
                       project_id, created_by, created_at, updated_at, active
                FROM dpai.database_connections 
                WHERE id = ?
                """;
        try {
            var list = jdbcTemplate.query(sql, rowMapper, id);
            return list.stream().findFirst();
        } catch (DataAccessException dae) {
            log.error("Error finding connection by id={}: {}", id, dae.getMessage(), dae);
            throw dae;
        }
    }

    public List<DatabaseConnectionModel> findAll() {
        var sql = """
                SELECT id, name, description, db_type, host, port, database, username, password, jdbc_url, 
                       project_id, created_by, created_at, updated_at, active
                FROM dpai.database_connections 
                ORDER BY created_at DESC
                """;
        try {
            return jdbcTemplate.query(sql, rowMapper);
        } catch (DataAccessException dae) {
            log.error("Error finding all connections: {}", dae.getMessage(), dae);
            throw dae;
        }
    }

    public List<DatabaseConnectionModel> findByProjectId(UUID projectId) {
        var sql = """
                SELECT id, name, description, db_type, host, port, database, username, password, jdbc_url, 
                       project_id, created_by, created_at, updated_at, active
                FROM dpai.database_connections 
                WHERE project_id = ?
                ORDER BY created_at DESC
                """;
        try {
            return jdbcTemplate.query(sql, rowMapper, projectId);
        } catch (DataAccessException dae) {
            log.error("Error finding connections by projectId={}: {}", projectId, dae.getMessage(), dae);
            throw dae;
        }
    }

    public Optional<DatabaseConnectionModel> updateById(UUID id, String name, String description,
                                                        String host, Integer port, String database,
                                                        String username, String password, Boolean active) {
        var sql = """
                UPDATE dpai.database_connections
                SET name = COALESCE(?, name),
                    description = COALESCE(?, description),
                    host = COALESCE(?, host),
                    port = COALESCE(?, port),
                    database = COALESCE(?, database),
                    username = COALESCE(?, username),
                    password = COALESCE(?, password),
                    active = COALESCE(?, active),
                    updated_at = now()
                WHERE id = ?
                RETURNING id, name, description, db_type, host, port, database, username, password, jdbc_url, 
                          project_id, created_by, created_at, updated_at, active
                """;
        try {
            List<DatabaseConnectionModel> list = jdbcTemplate.query(
                    sql, rowMapper, name, description, host, port, database, username, password, active, id
            );
            return list.stream().findFirst();
        } catch (DataAccessException dae) {
            log.error("Error updating connection id={}: {}", id, dae.getMessage(), dae);
            throw dae;
        }
    }

    public boolean deleteById(UUID id) {
        var sql = "DELETE FROM dpai.database_connections WHERE id = ?";
        try {
            int updated = jdbcTemplate.update(sql, id);
            return updated > 0;
        } catch (DataAccessException dae) {
            log.error("Error deleting connection id={}: {}", id, dae.getMessage(), dae);
            throw dae;
        }
    }
}