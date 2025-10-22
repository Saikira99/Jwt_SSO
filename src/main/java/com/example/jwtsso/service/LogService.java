package com.example.jwtsso.service;

import ch.qos.logback.classic.spi.ILoggingEvent;
import com.example.jwtsso.dto.LogEntry;
import com.example.jwtsso.logging.InMemoryLogAppender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class LogService {

    @Value("${logging.file.path:logs}")
    private String logPath;

    @Value("${logging.file.name:jwt-sso.log}")
    private String logFileName;

    // ==================== In-Memory Logs ====================

    public List<LogEntry> getRecentLogs(int count) {
        InMemoryLogAppender appender = InMemoryLogAppender.getInstance();
        if (appender == null) {
            throw new IllegalStateException("In-memory log appender not configured");
        }

        return appender.getEvents(count).stream()
                .map(this::toLogEntry)
                .collect(Collectors.toList());
    }

    public List<LogEntry> getLogsByLevel(String level, int maxResults) {
        InMemoryLogAppender appender = InMemoryLogAppender.getInstance();
        if (appender == null) {
            throw new IllegalStateException("In-memory log appender not configured");
        }

        return appender.getEventsByLevel(level, maxResults).stream()
                .map(this::toLogEntry)
                .collect(Collectors.toList());
    }

    public List<LogEntry> searchInMemoryLogs(String keyword, int maxResults) {
        InMemoryLogAppender appender = InMemoryLogAppender.getInstance();
        if (appender == null) {
            throw new IllegalStateException("In-memory log appender not configured");
        }

        return appender.searchEvents(keyword, maxResults).stream()
                .map(this::toLogEntry)
                .collect(Collectors.toList());
    }

    public void clearInMemoryLogs() {
        InMemoryLogAppender appender = InMemoryLogAppender.getInstance();
        if (appender != null) {
            appender.clear();
        }
    }

    public int getInMemoryLogCount() {
        InMemoryLogAppender appender = InMemoryLogAppender.getInstance();
        return appender != null ? appender.getSize() : 0;
    }

    // ==================== File-Based Logs ====================

    public List<String> getLogFiles() throws IOException {
        Path logDir = Paths.get(logPath);
        if (!Files.exists(logDir)) {
            return List.of();
        }

        return Files.list(logDir)
                .filter(path -> {
                    String name = path.getFileName().toString();
                    return name.endsWith(".log") || name.endsWith(".log.gz");
                })
                .map(path -> path.getFileName().toString())
                .sorted()
                .collect(Collectors.toList());
    }

    public List<String> readLogFile(String fileName, int lines) throws IOException {
        validateFileName(fileName);

        Path logFile = Paths.get(logPath, fileName);
        if (!Files.exists(logFile)) {
            throw new IllegalArgumentException("Log file not found: " + fileName);
        }

        List<String> allLines = Files.readAllLines(logFile);
        int totalLines = allLines.size();
        int startIndex = Math.max(0, totalLines - lines);

        return allLines.subList(startIndex, totalLines);
    }

    public List<String> searchLogFile(String fileName, String keyword, int maxResults) throws IOException {
        validateFileName(fileName);

        Path logFile = Paths.get(logPath, fileName);
        if (!Files.exists(logFile)) {
            throw new IllegalArgumentException("Log file not found: " + fileName);
        }

        return Files.lines(logFile)
                .filter(line -> line.toLowerCase().contains(keyword.toLowerCase()))
                .limit(maxResults)
                .collect(Collectors.toList());
    }

    public Path getLogFilePath(String fileName) {
        validateFileName(fileName);
        return Paths.get(logPath, fileName);
    }

    // ==================== Helper Methods ====================

    private void validateFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("File name cannot be empty");
        }

        // Security check - prevent directory traversal
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            throw new IllegalArgumentException("Invalid file name");
        }
    }

    private LogEntry toLogEntry(ILoggingEvent event) {
        return new LogEntry(
                LocalDateTime.ofInstant(
                        Instant.ofEpochMilli(event.getTimeStamp()),
                        ZoneId.systemDefault()
                ),
                event.getLevel().toString(),
                event.getLoggerName(),
                event.getThreadName(),
                event.getFormattedMessage(),
                event.getMDCPropertyMap()
        );
    }
}