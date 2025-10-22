package com.example.jwtsso.dto.database;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * DTOs for Database Connection operations
 */
public class DatabaseConnectionDTOs {

    public record CreateConnectionRequest(
            @NotBlank String name,
            String description,
            @NotBlank String dbType,
            @NotBlank String host,
            @NotNull Integer port,
            @NotBlank String database,
            @NotBlank String username,
            @NotBlank String password,
            UUID projectId
    ) {}

    public record UpdateConnectionRequest(
            String name,
            String description,
            String host,
            Integer port,
            String database,
            String username,
            String password,
            Boolean active
    ) {}

    public record TestConnectionRequest(
            @NotBlank String dbType,
            @NotBlank String host,
            @NotNull Integer port,
            @NotBlank String database,
            @NotBlank String username,
            @NotBlank String password
    ) {}

    public record ExecuteQueryRequest(
            @NotBlank String query,
            Integer maxRows
    ) {}

    public record ConnectionTestResult(
            boolean success,
            String message,
            Long responseTimeMs
    ) {}

    public record QueryResult(
            List<String> columns,
            List<Map<String, Object>> rows,
            Integer rowCount,
            Long executionTimeMs,
            String queryType
    ) {}

    public record DatabaseMetadata(
            String databaseName,
            String version,
            List<SchemaInfo> schemas
    ) {}

    public record SchemaInfo(
            String name,
            List<TableInfo> tables
    ) {}

    public record TableInfo(
            String name,
            String type,
            Long rowCount,
            List<ColumnInfo> columns
    ) {}

    public record ColumnInfo(
            String name,
            String dataType,
            boolean nullable,
            String defaultValue,
            boolean isPrimaryKey
    ) {}
}