package com.example.jwtsso.controller;

import com.example.jwtsso.model.UserModel;
import com.example.jwtsso.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Admin-only endpoint to create a user and assign roles.
     * Allowed roles to call this endpoint: ROLE_TOOL_ADMIN or ROLE_PROJECT_ADMIN.
     *
     * Request body (JSON):
     * {
     *   "username": "newuser",
     *   "password": "secret",
     *   "email": "user@example.com",
     *   "roles": ["ROLE_USER","ROLE_READ_ONLY"]
     * }
     */
    @PostMapping("/users")
    @PreAuthorize("hasAnyRole('TOOL_ADMIN','PROJECT_ADMIN')")
    public ResponseEntity<?> createUserByAdmin(@RequestBody @Valid CreateUserRequest request) {
        // create user and assign roles
        UserModel u = userService.createUserByAdmin(request.username(), request.password(), request.email(), request.roles());
        return ResponseEntity.ok(Map.of(
                "id", u.getId(),
                "username", u.getUsername(),
                "rolesAssigned", request.roles()
        ));
    }
    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('TOOL_ADMIN','PROJECT_ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getAllUsersWithRoles() {
        List<Map<String, Object>> users = userService.getAllUsersWithRoles();
        return ResponseEntity.ok(users);
    }


    public static record CreateUserRequest(String username, String password, String email, List<String> roles) {}
}
