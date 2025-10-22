package com.example.jwtsso.controller;

import com.example.jwtsso.dto.LogEntry;
import com.example.jwtsso.dto.LogResponse;
import com.example.jwtsso.logging.InMemoryLogAppender;
import com.example.jwtsso.service.LogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/logs")
@PreAuthorize("hasRole('ROLE_TOOL_ADMIN')")
@Tag(name = "Logs", description = "Log management endpoints")
public class LogController {

    private final LogService logService;

    public LogController(LogService logService) {
        this.logService = logService;
    }

    // ==================== In-Memory Logs (Fast Access) ====================

    @GetMapping("/recent")
    @Operation(summary = "Get recent logs from memory", description = "Fast access to most recent logs")
    public ResponseEntity<LogResponse> getRecentLogs(
            @RequestParam(defaultValue = "100") int lines) {

        List<LogEntry> logs = logService.getRecentLogs(lines);

        LogResponse response = new LogResponse(
                "in-memory",
                logService.getInMemoryLogCount(),
                logs.size(),
                null,
                logs
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/level/{level}")
    @Operation(summary = "Get logs by level", description = "Filter logs by level (ERROR, WARN, INFO, DEBUG)")
    public ResponseEntity<LogResponse> getLogsByLevel(
            @PathVariable String level,
            @RequestParam(defaultValue = "100") int maxResults) {

        List<LogEntry> logs = logService.getLogsByLevel(level.toUpperCase(), maxResults);

        LogResponse response = new LogResponse(
                "in-memory",
                logService.getInMemoryLogCount(),
                logs.size(),
                null,
                logs
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/search")
    @Operation(summary = "Search logs in memory", description = "Quick search in recent logs")
    public ResponseEntity<LogResponse> searchLogs(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "100") int maxResults) {

        List<LogEntry> logs = logService.searchInMemoryLogs(keyword, maxResults);

        LogResponse response = new LogResponse(
                "in-memory",
                logService.getInMemoryLogCount(),
                logs.size(),
                null,
                logs
        );

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/clear")
    @Operation(summary = "Clear in-memory logs", description = "Clear all logs from memory")
    public ResponseEntity<String> clearInMemoryLogs() {
        logService.clearInMemoryLogs();
        return ResponseEntity.ok("In-memory logs cleared successfully");
    }

    // ==================== File-Based Logs (Historical Data) ====================

    @GetMapping("/files")
    @Operation(summary = "List all log files", description = "Get list of available log files")
    public ResponseEntity<List<String>> getLogFiles() throws IOException {
        return ResponseEntity.ok(logService.getLogFiles());
    }

    @GetMapping("/file/{fileName}")
    @Operation(summary = "Read log file", description = "Get contents of a specific log file")
    public ResponseEntity<LogResponse> getLogFile(
            @PathVariable String fileName,
            @RequestParam(defaultValue = "100") int lines) throws IOException {

        List<String> logLines = logService.readLogFile(fileName, lines);

        LogResponse response = new LogResponse(
                fileName,
                -1,
                logLines.size(),
                logLines,
                null
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/file/{fileName}/search")
    @Operation(summary = "Search in log file", description = "Search for keyword in a specific log file")
    public ResponseEntity<LogResponse> searchLogFile(
            @PathVariable String fileName,
            @RequestParam String keyword,
            @RequestParam(defaultValue = "100") int maxResults) throws IOException {

        List<String> logLines = logService.searchLogFile(fileName, keyword, maxResults);

        LogResponse response = new LogResponse(
                fileName,
                -1,
                logLines.size(),
                logLines,
                null
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/file/{fileName}/download")
    @Operation(summary = "Download log file", description = "Download complete log file")
    public ResponseEntity<Resource> downloadLogFile(@PathVariable String fileName) throws IOException {
        Path logFile = logService.getLogFilePath(fileName);

        if (!Files.exists(logFile)) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(logFile);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @GetMapping("/health")
    @Operation(summary = "Check logging system health", description = "Verify in-memory and file-based logging status")
    public ResponseEntity<?> getLoggingHealth() {
        boolean inMemoryAvailable = InMemoryLogAppender.isConfigured();
        int inMemoryCount = inMemoryAvailable ? InMemoryLogAppender.getInstance().getSize() : 0;

        try {
            List<String> logFiles = logService.getLogFiles();

            return ResponseEntity.ok(Map.of(
                    "inMemoryLogging", Map.of(
                            "enabled", inMemoryAvailable,
                            "currentCount", inMemoryCount,
                            "maxCapacity", 1000,
                            "status", inMemoryAvailable ? "HEALTHY" : "NOT_CONFIGURED"
                    ),
                    "fileBasedLogging", Map.of(
                            "enabled", true,
                            "logDirectory", "logs",
                            "availableFiles", logFiles.size(),
                            "files", logFiles,
                            "status", "HEALTHY"
                    ),
                    "overallStatus", inMemoryAvailable ? "HEALTHY" : "PARTIAL"
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                    "status", "ERROR",
                    "message", e.getMessage()
            ));
        }
    }
}