package com.example.jwtsso.controller;

import com.example.jwtsso.dto.common.ApiResponse;
import com.example.jwtsso.dto.database.DatabaseConnectionDTOs.*;
import com.example.jwtsso.model.DatabaseConnectionModel;
import com.example.jwtsso.model.UserModel;
import com.example.jwtsso.service.DatabaseConnectionService;
import com.example.jwtsso.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.security.Principal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Controller for managing Database Connections (DBeaver-like functionality)
 * Supports connection management, testing, metadata exploration, and query execution
 */
@RestController
@RequestMapping("/api/db-connections")
@Validated
@Tag(name = "Database Connections", description = "Manage database connections and execute queries")
public class DatabaseConnectionController {

    private final DatabaseConnectionService connectionService;
    private final UserService userService;

    public DatabaseConnectionController(DatabaseConnectionService connectionService, UserService userService) {
        this.connectionService = connectionService;
        this.userService = userService;
    }

    // --- Utility Methods ---

    private boolean hasAdminRole(Authentication auth) {
        if (auth == null) return false;
        for (GrantedAuthority ga : auth.getAuthorities()) {
            String r = ga.getAuthority();
            if ("ROLE_TOOL_ADMIN".equals(r) || "ROLE_PROJECT_ADMIN".equals(r) || "ROLE_ADMIN".equals(r)) {
                return true;
            }
        }
        return false;
    }

    private Optional<UUID> resolveUserId(Principal principal) {
        if (principal == null || principal.getName() == null) return Optional.empty();
        Optional<UserModel> maybe = userService.findByUsername(principal.getName());
        return maybe.map(UserModel::getId);
    }

    // --- Connection Management APIs ---

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create a new database connection")
    public ResponseEntity<ApiResponse<DatabaseConnectionModel>> createConnection(
            @Valid @RequestBody CreateConnectionRequest req,
            Principal principal,
            Authentication authentication) {

        Optional<UUID> creatorId = resolveUserId(principal);

        try {
            DatabaseConnectionModel created = connectionService.createConnection(
                    req.name().trim(),
                    req.description(),
                    req.dbType(),
                    req.host(),
                    req.port(),
                    req.database(),
                    req.username(),
                    req.password(),
                    req.projectId(),
                    creatorId.orElse(null)
            );

            URI location = URI.create("/api/db-connections/" + created.getId());
            return ResponseEntity.created(location)
                    .body(ApiResponse.success("Database connection created successfully", created));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.failure("Invalid connection data: " + ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500)
                    .body(ApiResponse.failure("Failed to create connection: " + ex.getMessage()));
        }
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List all database connections")
    public ResponseEntity<ApiResponse<List<DatabaseConnectionModel>>> listConnections() {
        List<DatabaseConnectionModel> connections = connectionService.listConnections();
        return ResponseEntity.ok(ApiResponse.success("Connections retrieved successfully", connections));
    }

    @GetMapping("/project/{projectId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List database connections for a specific project")
    public ResponseEntity<ApiResponse<List<DatabaseConnectionModel>>> listConnectionsByProject(
            @PathVariable("projectId") UUID projectId) {
        List<DatabaseConnectionModel> connections = connectionService.listConnectionsByProject(projectId);
        return ResponseEntity.ok(ApiResponse.success("Project connections retrieved successfully", connections));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get a database connection by ID")
    public ResponseEntity<ApiResponse<DatabaseConnectionModel>> getConnection(
            @PathVariable("id") UUID id) {
        return connectionService.getConnection(id)
                .map(conn -> ResponseEntity.ok(ApiResponse.success("Connection retrieved", conn)))
                .orElseGet(() -> ResponseEntity.status(404)
                        .body(ApiResponse.failure("Connection not found")));
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update a database connection")
    public ResponseEntity<ApiResponse<DatabaseConnectionModel>> updateConnection(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateConnectionRequest req,
            Principal principal,
            Authentication authentication) {

        Optional<DatabaseConnectionModel> maybe = connectionService.getConnection(id);
        if (maybe.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure("Connection not found"));
        }

        boolean isAdmin = hasAdminRole(authentication);
        Optional<UUID> userId = resolveUserId(principal);
        boolean isCreator = userId.isPresent() && Objects.equals(userId.get(), maybe.get().getCreatedBy());

        if (!isAdmin && !isCreator) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.failure("Forbidden — not connection creator or admin"));
        }

        try {
            Optional<DatabaseConnectionModel> updated = connectionService.updateConnection(
                    id, req.name(), req.description(), req.host(), req.port(),
                    req.database(), req.username(), req.password(), req.active()
            );
            return updated
                    .map(c -> ResponseEntity.ok(ApiResponse.success("Connection updated successfully", c)))
                    .orElseGet(() -> ResponseEntity.status(500)
                            .body(ApiResponse.failure("Failed to update connection")));
        } catch (Exception ex) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.failure("Invalid input: " + ex.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Delete a database connection")
    public ResponseEntity<ApiResponse<Void>> deleteConnection(
            @PathVariable("id") UUID id,
            Principal principal,
            Authentication authentication) {

        Optional<DatabaseConnectionModel> maybe = connectionService.getConnection(id);
        if (maybe.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure("Connection not found"));
        }

        boolean isAdmin = hasAdminRole(authentication);
        Optional<UUID> userId = resolveUserId(principal);
        boolean isCreator = userId.isPresent() && Objects.equals(userId.get(), maybe.get().getCreatedBy());

        if (!isAdmin && !isCreator) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.failure("Forbidden — not connection creator or admin"));
        }

        boolean deleted = connectionService.deleteConnection(id);
        return deleted
                ? ResponseEntity.ok(ApiResponse.success("Connection deleted successfully"))
                : ResponseEntity.status(500).body(ApiResponse.failure("Failed to delete connection"));
    }

    // --- Connection Testing API ---

    @PostMapping("/test")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Test database connection without saving")
    public ResponseEntity<ApiResponse<ConnectionTestResult>> testConnection(
            @Valid @RequestBody TestConnectionRequest req) {
        try {
            ConnectionTestResult result = connectionService.testConnection(
                    req.dbType(), req.host(), req.port(), req.database(), req.username(), req.password()
            );

            if (result.success()) {
                return ResponseEntity.ok(ApiResponse.success("Connection test successful", result));
            } else {
                return ResponseEntity.status(400)
                        .body(ApiResponse.failure("Connection test failed", result));
            }
        } catch (Exception ex) {
            return ResponseEntity.status(500)
                    .body(ApiResponse.failure("Connection test error: " + ex.getMessage()));
        }
    }

    @GetMapping("/{id}/test")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Test an existing database connection")
    public ResponseEntity<ApiResponse<ConnectionTestResult>> testExistingConnection(
            @PathVariable("id") UUID id) {

        Optional<DatabaseConnectionModel> connOpt = connectionService.getConnection(id);
        if (connOpt.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure("Connection not found"));
        }

        DatabaseConnectionModel conn = connOpt.get();
        try {
            ConnectionTestResult result = connectionService.testConnection(
                    conn.getDbType(), conn.getHost(), conn.getPort(),
                    conn.getDatabase(), conn.getUsername(), conn.getPassword()
            );

            if (result.success()) {
                return ResponseEntity.ok(ApiResponse.success("Connection test successful", result));
            } else {
                return ResponseEntity.status(400)
                        .body(ApiResponse.failure("Connection test failed", result));
            }
        } catch (Exception ex) {
            return ResponseEntity.status(500)
                    .body(ApiResponse.failure("Connection test error: " + ex.getMessage()));
        }
    }

    // --- Database Metadata APIs ---

    @GetMapping("/{id}/metadata")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get complete database metadata (databases, schemas, tables, columns)")
    public ResponseEntity<ApiResponse<DatabaseMetadata>> getDatabaseMetadata(
            @PathVariable("id") UUID id) {

        try {
            DatabaseMetadata metadata = connectionService.getDatabaseMetadata(id);
            return ResponseEntity.ok(ApiResponse.success("Metadata retrieved successfully", metadata));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure(ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500)
                    .body(ApiResponse.failure("Failed to retrieve metadata: " + ex.getMessage()));
        }
    }

    @GetMapping("/{id}/schemas")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List all schemas in the database")
    public ResponseEntity<ApiResponse<List<SchemaInfo>>> listSchemas(
            @PathVariable("id") UUID id) {

        try {
            List<SchemaInfo> schemas = connectionService.listSchemasnew(id);
            return ResponseEntity.ok(ApiResponse.success("Schemas retrieved successfully", schemas));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure(ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500)
                    .body(ApiResponse.failure("Failed to list schemas: " + ex.getMessage()));
        }
    }

    @GetMapping("/{id}/schemas/{schemaName}/tables")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List all tables in a schema")
    public ResponseEntity<ApiResponse<List<TableInfo>>> listTables(
            @PathVariable("id") UUID id,
            @PathVariable("schemaName") String schemaName) {

        try {
            List<TableInfo> tables = connectionService.listTables(id, schemaName);
            return ResponseEntity.ok(ApiResponse.success("Tables retrieved successfully", tables));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure(ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500)
                    .body(ApiResponse.failure("Failed to list tables: " + ex.getMessage()));
        }
    }

    @GetMapping("/{id}/schemas/{schemaName}/tables/{tableName}/columns")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List all columns in a table")
    public ResponseEntity<ApiResponse<List<ColumnInfo>>> listColumns(
            @PathVariable("id") UUID id,
            @PathVariable("schemaName") String schemaName,
            @PathVariable("tableName") String tableName) {

        try {
            List<ColumnInfo> columns = connectionService.listColumns(id, schemaName, tableName);
            return ResponseEntity.ok(ApiResponse.success("Columns retrieved successfully", columns));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure(ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500)
                    .body(ApiResponse.failure("Failed to list columns: " + ex.getMessage()));
        }
    }

    // --- Query Execution API ---

    @PostMapping("/{id}/execute")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Execute a SQL query on the database connection")
    public ResponseEntity<ApiResponse<QueryResult>> executeQuery(
            @PathVariable("id") UUID id,
            @Valid @RequestBody ExecuteQueryRequest req) {

        try {
            QueryResult result = connectionService.executeQuery(id, req.query(), req.maxRows());
            return ResponseEntity.ok(ApiResponse.success("Query executed successfully", result));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.failure(ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(400)
                    .body(ApiResponse.failure("Query execution failed: " + ex.getMessage()));
        }
    }
}