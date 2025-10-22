package com.example.jwtsso.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.*;

/**
 * Repository for managing project member assignments and their roles.
 */
@Repository
public class ProjectMemberRepositoryJdbc {

    private static final Logger log = LoggerFactory.getLogger(ProjectMemberRepositoryJdbc.class);

    private final JdbcTemplate jdbcTemplate;

    public ProjectMemberRepositoryJdbc(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Get all members of a given project along with their roles.
     */
    public List<Map<String, Object>> findMembersByProjectId(UUID projectId) {
        String sql = """
            SELECT u.id AS user_id, u.username, u.email, pm.role_name
              FROM dpai.project_members pm
              JOIN dpai.users u ON u.id = pm.user_id
             WHERE pm.project_id = ?
             ORDER BY u.username
        """;

        log.debug("Fetching members for projectId={}", projectId);
        try {
            return jdbcTemplate.query(sql, (rs, rowNum) -> {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("userId", rs.getObject("user_id", UUID.class));
                map.put("username", rs.getString("username"));
                map.put("email", rs.getString("email"));
                map.put("projectRole", rs.getString("role_name"));
                return map;
            }, projectId);
        } catch (DataAccessException ex) {
            log.error("Error while fetching members for projectId={}: {}", projectId, ex.getMessage(), ex);
            return Collections.emptyList();
        }
    }

    /**
     * Add or update a project member with a specific role.
     */
    public boolean addMemberToProject(UUID projectId, UUID userId, String roleName) {
        String sql = """
            INSERT INTO dpai.project_members (project_id, user_id, role_name)
            VALUES (?, ?, ?)
            ON CONFLICT (project_id, user_id)
            DO UPDATE SET role_name = EXCLUDED.role_name
        """;

        log.debug("Adding/updating member userId={} in projectId={} with role={}", userId, projectId, roleName);
        try {
            int updated = jdbcTemplate.update(sql, projectId, userId, roleName);
            log.info("Member userId={} successfully added/updated in projectId={} (rows affected={})",
                    userId, projectId, updated);
            return updated > 0;
        } catch (DataAccessException ex) {
            log.error("Failed to add/update member userId={} in projectId={}: {}", userId, projectId, ex.getMessage(), ex);
            return false;
        }
    }

    /**
     * Update an existing member’s role in a project.
     */
    public boolean updateMemberRole(UUID projectId, UUID userId, String roleName) {
        String sql = """
            UPDATE dpai.project_members
               SET role_name = ?
             WHERE project_id = ? AND user_id = ?
        """;

        log.debug("Updating role for userId={} in projectId={} to {}", userId, projectId, roleName);
        try {
            int updated = jdbcTemplate.update(sql, roleName, projectId, userId);
            if (updated > 0) {
                log.info("Role updated for userId={} in projectId={} to {}", userId, projectId, roleName);
            } else {
                log.warn("No record updated for userId={} in projectId={} (maybe not a member?)", userId, projectId);
            }
            return updated > 0;
        } catch (DataAccessException ex) {
            log.error("Error updating role for userId={} in projectId={}: {}", userId, projectId, ex.getMessage(), ex);
            return false;
        }
    }

    /**
     * Remove a user from a project.
     */
    public boolean removeMember(UUID projectId, UUID userId) {
        String sql = "DELETE FROM dpai.project_members WHERE project_id = ? AND user_id = ?";

        log.debug("Removing member userId={} from projectId={}", userId, projectId);
        try {
            int deleted = jdbcTemplate.update(sql, projectId, userId);
            if (deleted > 0) {
                log.info("Member userId={} removed from projectId={}", userId, projectId);
            } else {
                log.warn("Member userId={} not found in projectId={} — no deletion occurred", userId, projectId);
            }
            return deleted > 0;
        } catch (DataAccessException ex) {
            log.error("Error removing member userId={} from projectId={}: {}", userId, projectId, ex.getMessage(), ex);
            return false;
        }
    }

    /**
     * Check if a user is already a member of a given project.
     */
    public boolean isUserMemberOfProject(UUID projectId, UUID userId) {
        String sql = """
            SELECT COUNT(*) FROM dpai.project_members
             WHERE project_id = ? AND user_id = ?
        """;
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, projectId, userId);
            boolean isMember = count != null && count > 0;
            log.debug("Checked membership: userId={} projectId={} => {}", userId, projectId, isMember);
            return isMember;
        } catch (DataAccessException ex) {
            log.error("Error checking membership for userId={} in projectId={}: {}", userId, projectId, ex.getMessage(), ex);
            return false;
        }
    }

    /**
     * Count total members in a project.
     */
    public int countMembersByProjectId(UUID projectId) {
        String sql = "SELECT COUNT(*) FROM dpai.project_members WHERE project_id = ?";
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, projectId);
            log.debug("Counted {} members for projectId={}", count, projectId);
            return count != null ? count : 0;
        } catch (DataAccessException ex) {
            log.error("Error counting members for projectId={}: {}", projectId, ex.getMessage(), ex);
            return 0;
        }
    }
}
