package com.example.jwtsso.dto;

import java.time.LocalDateTime;

public record LogFileInfo(
        String fileName,
        long sizeInBytes,
        LocalDateTime lastModified,
        boolean compressed
) {
}