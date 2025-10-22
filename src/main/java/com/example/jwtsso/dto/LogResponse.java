package com.example.jwtsso.dto;

import java.util.List;

public record LogResponse(
        String source,
        int totalLines,
        int returnedLines,
        List<String> rawLogs,
        List<LogEntry> structuredLogs
) {
}