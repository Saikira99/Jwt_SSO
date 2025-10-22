package com.example.jwtsso.controller;

import com.example.jwtsso.dto.common.ApiResponse;
import com.example.jwtsso.dto.project.AddProjectMemberRequest;
import com.example.jwtsso.model.ProjectModel;
import com.example.jwtsso.model.UserModel;
import com.example.jwtsso.service.ProjectService;
import com.example.jwtsso.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.security.Principal;
import java.util.*;

/**
 * Controller for managing Projects and their Members.
 * All endpoints return a unified ApiResponse structure for consistency.
 */
@RestController
@RequestMapping("/api/projects")
@Validated
public class ProjectController {

    private final ProjectService projectService;
    private final UserService userService;

    public ProjectController(ProjectService projectService, UserService userService) {
        this.projectService = projectService;
        this.userService = userService;
    }

    public static record CreateProjectRequest(@NotBlank String name, String description) {}
    public static record UpdateProjectRequest(String name, String description) {}

    // --- Utility Methods ---

    private boolean hasAdminRole(Authentication auth) {
        if (auth == null) return false;
        for (GrantedAuthority ga : auth.getAuthorities()) {
            String r = ga.getAuthority();
            if ("ROLE_TOOL_ADMIN".equals(r) || "ROLE_PROJECT_ADMIN".equals(r) || "ROLE_ADMIN".equals(r)) {
                return true;
            }
        }
        return false;
    }

    private Optional<UUID> resolveUserId(Principal principal) {
        if (principal == null || principal.getName() == null) return Optional.empty();
        Optional<UserModel> maybe = userService.findByUsername(principal.getName());
        return maybe.map(UserModel::getId);
    }

    // --- Project APIs ---

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create a new project (admin only)")
    public ResponseEntity<ApiResponse<ProjectModel>> createProject(
            @Valid @RequestBody CreateProjectRequest req,
            Principal principal,
            Authentication authentication) {

        if (!hasAdminRole(authentication)) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.failure("Forbidden — requires admin role"));
        }

        Optional<UUID> creatorId = resolveUserId(principal);
        try {
            ProjectModel created = projectService.createProject(
                    req.name().trim(), req.description(), creatorId.orElse(null));
            URI location = URI.create("/api/projects/" + created.getId());
            return ResponseEntity.created(location)
                    .body(ApiResponse.success("Project created successfully", created));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.failure("Invalid project data: " + ex.getMessage()));
        }
    }

    @GetMapping
    @Operation(summary = "List all projects")
    public ResponseEntity<ApiResponse<List<ProjectModel>>> listProjects() {
        List<ProjectModel> projects = projectService.listProjects();
        return ResponseEntity.ok(ApiResponse.success("Projects retrieved successfully", projects));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a project by ID")
    public ResponseEntity<ApiResponse<ProjectModel>> getProject(@PathVariable("id") UUID id) {
        return projectService.getProject(id)
                .map(project -> ResponseEntity.ok(ApiResponse.success("Project retrieved", project)))
                .orElseGet(() -> ResponseEntity.status(404)
                        .body(ApiResponse.failure("Project not found")));
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update a project by ID")
    public ResponseEntity<ApiResponse<ProjectModel>> updateProject(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateProjectRequest req,
            Principal principal,
            Authentication authentication) {

        Optional<ProjectModel> maybe = projectService.getProject(id);
        if (maybe.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure("Project not found"));
        }

        boolean isAdmin = hasAdminRole(authentication);
        Optional<UUID> userId = resolveUserId(principal);
        boolean isCreator = userId.isPresent() && Objects.equals(userId.get(), maybe.get().getCreatedBy());

        if (!isAdmin && !isCreator) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.failure("Forbidden — not project creator or admin"));
        }

        try {
            Optional<ProjectModel> updated = projectService.updateProject(id, req.name(), req.description());
            return updated
                    .map(p -> ResponseEntity.ok(ApiResponse.success("Project updated successfully", p)))
                    .orElseGet(() -> ResponseEntity.status(500)
                            .body(ApiResponse.failure("Failed to update project")));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.failure("Invalid input: " + ex.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Delete a project by ID")
    public ResponseEntity<ApiResponse<Void>> deleteProject(
            @PathVariable("id") UUID id,
            Principal principal,
            Authentication authentication) {

        Optional<ProjectModel> maybe = projectService.getProject(id);
        if (maybe.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure("Project not found"));
        }

        boolean isAdmin = hasAdminRole(authentication);
        Optional<UUID> userId = resolveUserId(principal);
        boolean isCreator = userId.isPresent() && Objects.equals(userId.get(), maybe.get().getCreatedBy());

        if (!isAdmin && !isCreator) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.failure("Forbidden — not project creator or admin"));
        }

        boolean deleted = projectService.deleteProject(id);
        return deleted
                ? ResponseEntity.ok(ApiResponse.success("Project deleted successfully"))
                : ResponseEntity.status(500).body(ApiResponse.failure("Failed to delete project"));
    }

    // --- Project Members APIs ---

    @GetMapping("/{projectId}/members")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get all members of a project with their roles")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getProjectMembers(
            @PathVariable("projectId") UUID projectId,
            Principal principal,
            Authentication authentication) {

        Optional<ProjectModel> project = projectService.getProject(projectId);
        if (project.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure("Project not found"));
        }

        boolean isAdmin = hasAdminRole(authentication);
        Optional<UUID> currentUserId = resolveUserId(principal);
        boolean isCreator = currentUserId.isPresent() &&
                Objects.equals(currentUserId.get(), project.get().getCreatedBy());

        if (!isAdmin && !isCreator) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.failure("Forbidden — not admin or creator"));
        }

        var members = projectService.getProjectMembers(projectId);
        return ResponseEntity.ok(ApiResponse.success("Members retrieved successfully", members));
    }

    @PostMapping("/{projectId}/members")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Add a member to a project (admin or creator only)")
    public ResponseEntity<ApiResponse<Void>> addProjectMember(
            @PathVariable("projectId") UUID projectId,
            @Valid @RequestBody AddProjectMemberRequest request,
            Principal principal,
            Authentication authentication) {

        Optional<ProjectModel> project = projectService.getProject(projectId);
        if (project.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure("Project not found"));
        }

        boolean isAdmin = hasAdminRole(authentication);
        Optional<UUID> currentUserId = resolveUserId(principal);
        boolean isCreator = currentUserId.isPresent() &&
                Objects.equals(currentUserId.get(), project.get().getCreatedBy());

        if (!isAdmin && !isCreator) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.failure("Forbidden — not admin or creator"));
        }

        boolean added = projectService.addMember(projectId, request.userId(), request.roleName());
        return added
                ? ResponseEntity.ok(ApiResponse.success("Member added/updated successfully"))
                : ResponseEntity.status(500).body(ApiResponse.failure("Failed to add member"));
    }

    @PutMapping("/{projectId}/members/{userId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update a member's role in a project")
    public ResponseEntity<ApiResponse<Void>> updateMemberRole(
            @PathVariable("projectId") UUID projectId,
            @PathVariable("userId") UUID userId,
            @RequestBody Map<String, Object> body,
            Principal principal,
            Authentication authentication) {

        Optional<ProjectModel> project = projectService.getProject(projectId);
        if (project.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure("Project not found"));
        }

        boolean isAdmin = hasAdminRole(authentication);
        Optional<UUID> currentUserId = resolveUserId(principal);
        boolean isCreator = currentUserId.isPresent() &&
                Objects.equals(currentUserId.get(), project.get().getCreatedBy());

        if (!isAdmin && !isCreator) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.failure("Forbidden — not admin or creator"));
        }

        String newRole = body.get("roleName").toString();
        boolean updated = projectService.updateMemberRole(projectId, userId, newRole);
        return updated
                ? ResponseEntity.ok(ApiResponse.success("Member role updated successfully"))
                : ResponseEntity.status(404).body(ApiResponse.failure("Member not found or unchanged"));
    }

    @DeleteMapping("/{projectId}/members/{userId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Remove a member from a project")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable("projectId") UUID projectId,
            @PathVariable("userId") UUID userId,
            Principal principal,
            Authentication authentication) {

        Optional<ProjectModel> project = projectService.getProject(projectId);
        if (project.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure("Project not found"));
        }

        boolean isAdmin = hasAdminRole(authentication);
        Optional<UUID> currentUserId = resolveUserId(principal);
        boolean isCreator = currentUserId.isPresent() &&
                Objects.equals(currentUserId.get(), project.get().getCreatedBy());

        if (!isAdmin && !isCreator) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.failure("Forbidden — not admin or creator"));
        }

        boolean removed = projectService.removeMember(projectId, userId);
        return removed
                ? ResponseEntity.ok(ApiResponse.success("Member removed successfully"))
                : ResponseEntity.status(404).body(ApiResponse.failure("Member not found"));
    }
}
