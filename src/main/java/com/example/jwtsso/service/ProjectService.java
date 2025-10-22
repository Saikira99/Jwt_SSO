package com.example.jwtsso.service;

import com.example.jwtsso.model.ProjectModel;
import com.example.jwtsso.repository.ProjectMemberRepositoryJdbc;
import com.example.jwtsso.repository.ProjectRepositoryJdbc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class ProjectService {

    private static final Logger log = LoggerFactory.getLogger(ProjectService.class);

    private final ProjectRepositoryJdbc projectRepositoryJdbc;
    private final ProjectMemberRepositoryJdbc projectMemberRepositoryJdbc;

    public ProjectService(ProjectRepositoryJdbc projectRepositoryJdbc, ProjectMemberRepositoryJdbc projectMemberRepositoryJdbc) {
        this.projectRepositoryJdbc = projectRepositoryJdbc;
        this.projectMemberRepositoryJdbc = projectMemberRepositoryJdbc;
    }

    public ProjectModel createProject(String name, String description, UUID createdBy) {
        log.debug("createProject called with name='{}', createdBy={}", name, createdBy);
        if (name == null || name.isBlank()) {
            log.warn("createProject validation failed: name is required");
            throw new IllegalArgumentException("project name is required");
        }

        if (projectRepositoryJdbc.existsByName(name)) {
            log.warn("createProject failed: project with name='{}' already exists", name);
            throw new IllegalArgumentException("project with same name already exists");
        }

        ProjectModel p = new ProjectModel();
        p.setName(name.trim());
        p.setDescription(description);
        p.setCreatedBy(createdBy);

        ProjectModel saved = projectRepositoryJdbc.save(p);
        log.info("Project created: id={} name='{}' createdBy={}", saved.getId(), saved.getName(), saved.getCreatedBy());
        return saved;
    }

    public Optional<ProjectModel> getProject(UUID id) {
        log.debug("getProject called for id={}", id);
        Optional<ProjectModel> project = projectRepositoryJdbc.findById(id);
        if (project.isPresent()) {
            log.debug("getProject found id={} name='{}'", id, project.get().getName());
        } else {
            log.debug("getProject not found for id={}", id);
        }
        return project;
    }

    public List<ProjectModel> listProjects() {
        log.debug("listProjects called");
        List<ProjectModel> list = projectRepositoryJdbc.findAll();
        log.info("listProjects returned {} projects", list.size());
        return list;
    }

    public Optional<ProjectModel> updateProject(UUID id, String name, String description) {
        log.debug("updateProject called for id={}, name='{}'", id, name);
        if (name != null && name.isBlank()) {
            log.warn("updateProject validation failed: provided name is blank");
            throw new IllegalArgumentException("project name cannot be blank");
        }

        Optional<ProjectModel> updated = projectRepositoryJdbc.updateById(id, name == null ? null : name.trim(), description);
        if (updated.isPresent()) {
            log.info("Project updated: id={} name='{}'", updated.get().getId(), updated.get().getName());
        } else {
            log.warn("updateProject: project not found id={}", id);
        }
        return updated;
    }

    public boolean deleteProject(UUID id) {
        log.debug("deleteProject called for id={}", id);
        boolean deleted = projectRepositoryJdbc.deleteById(id);
        if (deleted) {
            log.info("Project deleted: id={}", id);
        } else {
            log.warn("deleteProject: project not found or not deleted id={}", id);
        }
        return deleted;
    }

    public List<Map<String, Object>> getProjectMembers(UUID projectId) {
        return projectMemberRepositoryJdbc.findMembersByProjectId(projectId);
    }

    public boolean addMember(UUID projectId, UUID userId, String roleName) {
        return projectMemberRepositoryJdbc.addMemberToProject(projectId, userId, roleName);
    }

    public boolean updateMemberRole(UUID projectId, UUID userId, String newRole) {
        return projectMemberRepositoryJdbc.updateMemberRole(projectId, userId, newRole);
    }

    public boolean removeMember(UUID projectId, UUID userId) {
        return projectMemberRepositoryJdbc.removeMember(projectId, userId);
    }
}
