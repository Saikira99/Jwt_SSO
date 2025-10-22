package com.example.jwtsso.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record LogEntry(
        LocalDateTime timestamp,
        String level,
        String logger,
        String thread,
        String message,
        Map<String, String> mdc
) {
}