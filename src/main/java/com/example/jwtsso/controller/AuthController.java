package com.example.jwtsso.controller;

import com.example.jwtsso.dto.AuthRequest;
import com.example.jwtsso.dto.AuthResponse;
import com.example.jwtsso.dto.RefreshRequest;
import com.example.jwtsso.dto.RegisterRequest;
import com.example.jwtsso.model.UserModel;
import com.example.jwtsso.service.AuthService;
import com.example.jwtsso.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        return authService.authenticate(request.username(), request.password())
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(401).body("Invalid credentials"));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        UserModel u = userService.createUser(request.username(), request.password(), request.email());
        return ResponseEntity.ok(u.getId());
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken())
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(401).body("Invalid or expired refresh token"));
    }
}
