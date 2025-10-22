package com.example.jwtsso.repository;

import com.example.jwtsso.model.ProjectModel;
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
public class ProjectRepositoryJdbc {

    private static final Logger log = LoggerFactory.getLogger(ProjectRepositoryJdbc.class);

    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<ProjectModel> rowMapper = (rs, rn) -> {
        ProjectModel p = new ProjectModel();
        p.setId(rs.getObject("id", UUID.class));
        p.setName(rs.getString("name"));
        p.setDescription(rs.getString("description"));
        p.setCreatedBy(rs.getObject("created_by", UUID.class));
        p.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
        return p;
    };

    public ProjectRepositoryJdbc(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public ProjectModel save(ProjectModel project) {
        var sql = """
                INSERT INTO dpai.projects (id, name, description, created_by)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (name) DO UPDATE
                  SET description = EXCLUDED.description
                RETURNING id, name, description, created_by, created_at
                """;
        UUID id = project.getId() == null ? UUID.randomUUID() : project.getId();
        try {
            log.debug("Executing save SQL. name='{}' createdBy={}", project.getName(), project.getCreatedBy());
            ProjectModel saved = jdbcTemplate.queryForObject(
                    sql,
                    rowMapper,
                    id, project.getName(), project.getDescription(), project.getCreatedBy()
            );
            log.debug("save returned id={}", saved.getId());
            return saved;
        } catch (DataAccessException dae) {
            log.error("Error saving project name='{}'. SQL: {}\nCause: {}", project.getName(), sql, dae.getMessage(), dae);
            throw dae;
        }
    }

    public Optional<ProjectModel> findById(UUID id) {
        var sql = "SELECT id, name, description, created_by, created_at FROM dpai.projects WHERE id = ?";
        try {
            log.debug("Executing findById SQL for id={}", id);
            var list = jdbcTemplate.query(sql, rowMapper, id);
            return list.stream().findFirst();
        } catch (DataAccessException dae) {
            log.error("Error querying project by id={}. SQL: {}\nCause: {}", id, sql, dae.getMessage(), dae);
            throw dae;
        }
    }

    public List<ProjectModel> findAll() {
        var sql = "SELECT id, name, description, created_by, created_at FROM dpai.projects ORDER BY created_at DESC";
        try {
            log.debug("Executing findAll SQL");
            var list = jdbcTemplate.query(sql, rowMapper);
            log.debug("findAll returned {} rows", list.size());
            return list;
        } catch (DataAccessException dae) {
            log.error("Error querying all projects. SQL: {}\nCause: {}", sql, dae.getMessage(), dae);
            throw dae;
        }
    }

    public boolean existsByName(String name) {
        var sql = "SELECT 1 FROM dpai.projects WHERE name = ? LIMIT 1";
        try {
            log.debug("Checking existsByName for '{}'", name);
            var list = jdbcTemplate.queryForList(sql, new Object[]{name}, Integer.class);
            boolean exists = !list.isEmpty();
            log.debug("existsByName('{}') -> {}", name, exists);
            return exists;
        } catch (DataAccessException dae) {
            log.error("Error checking project existence name='{}'. SQL: {}\nCause: {}", name, sql, dae.getMessage(), dae);
            throw dae;
        }
    }

    /**
     * Update project fields by id. Returns updated project or empty if not found.
     */
    public Optional<ProjectModel> updateById(UUID id, String name, String description) {
        var sql = """
                UPDATE dpai.projects
                   SET name = COALESCE(?, name),
                       description = COALESCE(?, description)
                 WHERE id = ?
                 RETURNING id, name, description, created_by, created_at
                """;
        try {
            log.debug("Executing updateById for id={} name='{}'", id, name);
            List<ProjectModel> list = jdbcTemplate.query(sql, rowMapper, name, description, id);
            return list.stream().findFirst();
        } catch (DataAccessException dae) {
            log.error("Error updating project id={}. SQL: {}\nCause: {}", id, sql, dae.getMessage(), dae);
            throw dae;
        }
    }

    /**
     * Delete project by id. Returns true if a row was deleted.
     */
    public boolean deleteById(UUID id) {
        var sql = "DELETE FROM dpai.projects WHERE id = ?";
        try {
            log.debug("Executing deleteById for id={}", id);
            int updated = jdbcTemplate.update(sql, id);
            log.debug("deleteById updated rows={}", updated);
            return updated > 0;
        } catch (DataAccessException dae) {
            log.error("Error deleting project id={}. SQL: {}\nCause: {}", id, sql, dae.getMessage(), dae);
            throw dae;
        }
    }
}
