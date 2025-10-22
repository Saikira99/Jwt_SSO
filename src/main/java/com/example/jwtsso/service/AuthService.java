package com.example.jwtsso.service;

import com.example.jwtsso.dto.AuthResponse;
import com.example.jwtsso.model.UserModel;
import com.example.jwtsso.util.JwtUtil;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;

    public AuthService(UserService userService, JwtUtil jwtUtil, RefreshTokenService refreshTokenService) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
        this.refreshTokenService = refreshTokenService;
    }

    public Optional<AuthResponse> authenticate(String username, String password) {
        Optional<UserModel> opt = userService.findByUsername(username);
        if (opt.isEmpty()) return Optional.empty();
        UserModel user = opt.get();
        if (!userService.checkPassword(password, user.getPassword())) return Optional.empty();

        String access = jwtUtil.generateAccessToken(username);
        String refresh = refreshTokenService.createAndStoreRefreshToken(username, user.getId());
        long expiresIn = jwtUtil.getExpiryFromToken(access).getTime() / 1000L;
        return Optional.of(new AuthResponse(access, refresh, "Bearer", expiresIn));
    }

    public Optional<AuthResponse> refresh(String refreshToken) {
        var maybeUserId = refreshTokenService.validateRefreshToken(refreshToken);
        if (maybeUserId.isEmpty()) return Optional.empty();
        var userId = maybeUserId.get();
        var maybeUser = userService.findById(userId);
        if (maybeUser.isEmpty()) return Optional.empty();
        var user = maybeUser.get();
        String access = jwtUtil.generateAccessToken(user.getUsername());
        String refresh = refreshTokenService.createAndStoreRefreshToken(user.getUsername(), user.getId());
        // revoke previous refresh token
        refreshTokenService.revoke(refreshToken);
        long expiresIn = jwtUtil.getExpiryFromToken(access).getTime() / 1000L;
        return Optional.of(new AuthResponse(access, refresh, "Bearer", expiresIn));
    }
}
