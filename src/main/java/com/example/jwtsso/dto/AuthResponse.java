package com.example.jwtsso.dto;

public record AuthResponse(String accessToken, String refreshToken, String tokenType, long expiresIn) {}
