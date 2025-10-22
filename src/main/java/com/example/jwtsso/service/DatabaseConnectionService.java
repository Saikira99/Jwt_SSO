package com.example.jwtsso.service;

import com.example.jwtsso.dto.database.DatabaseConnectionDTOs.*;
import com.example.jwtsso.model.DatabaseConnectionModel;
import com.example.jwtsso.repository.DatabaseConnectionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

@Service
public class DatabaseConnectionService {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConnectionService.class);
    private final DatabaseConnectionRepository repository;
    private final Map<UUID, DataSource> connectionPool = new HashMap<>();

    public DatabaseConnectionService(DatabaseConnectionRepository repository) {
        this.repository = repository;
    }

    // Connection Management
    public DatabaseConnectionModel createConnection(String name, String description, String dbType,
                                                    String host, Integer port, String database,
                                                    String username, String password, UUID projectId, UUID createdBy) {
        log.debug("Creating connection: name='{}', dbType={}, host={}", name, dbType, host);

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Connection name is required");
        }

        String jdbcUrl = buildJdbcUrl(dbType, host, port, database);

        DatabaseConnectionModel conn = new DatabaseConnectionModel();
        conn.setName(name.trim());
        conn.setDescription(description);
        conn.setDbType(dbType.toLowerCase());
        conn.setHost(host);
        conn.setPort(port);
        conn.setDatabase(database);
        conn.setUsername(username);
        conn.setPassword(password); // In production, encrypt this
        conn.setJdbcUrl(jdbcUrl);
        conn.setProjectId(projectId);
        conn.setCreatedBy(createdBy);
        conn.setActive(true);

        DatabaseConnectionModel saved = repository.save(conn);
        log.info("Connection created: id={}, name='{}'", saved.getId(), saved.getName());
        return saved;
    }

    public Optional<DatabaseConnectionModel> getConnection(UUID id) {
        return repository.findById(id);
    }

    public List<DatabaseConnectionModel> listConnections() {
        return repository.findAll();
    }

    public List<DatabaseConnectionModel> listConnectionsByProject(UUID projectId) {
        return repository.findByProjectId(projectId);
    }

    public Optional<DatabaseConnectionModel> updateConnection(UUID id, String name, String description,
                                                              String host, Integer port, String database,
                                                              String username, String password, Boolean active) {
        // Clear cached connection if exists
        connectionPool.remove(id);
        return repository.updateById(id, name, description, host, port, database, username, password, active);
    }

    public boolean deleteConnection(UUID id) {
        connectionPool.remove(id);
        return repository.deleteById(id);
    }

    // Connection Testing
    public ConnectionTestResult testConnection(String dbType, String host, Integer port,
                                               String database, String username, String password) {
        long startTime = System.currentTimeMillis();
        String jdbcUrl = buildJdbcUrl(dbType, host, port, database);

        try (Connection conn = DriverManager.getConnection(jdbcUrl, username, password)) {
            DatabaseMetaData metaData = conn.getMetaData();
            String dbVersion = metaData.getDatabaseProductName() + " " + metaData.getDatabaseProductVersion();
            long responseTime = System.currentTimeMillis() - startTime;

            log.info("Connection test successful: {} - {}ms", dbVersion, responseTime);
            return new ConnectionTestResult(true, "Connected successfully to " + dbVersion, responseTime);
        } catch (SQLException e) {
            long responseTime = System.currentTimeMillis() - startTime;
            log.error("Connection test failed: {}", e.getMessage());
            return new ConnectionTestResult(false, "Connection failed: " + e.getMessage(), responseTime);
        }
    }

    // Database Metadata
    public DatabaseMetadata getDatabaseMetadata(UUID connectionId) {
        Optional<DatabaseConnectionModel> connOpt = repository.findById(connectionId);
        if (connOpt.isEmpty()) {
            throw new IllegalArgumentException("Connection not found");
        }

        DatabaseConnectionModel conn = connOpt.get();
        try (Connection jdbcConn = getJdbcConnection(conn)) {
            DatabaseMetaData metaData = jdbcConn.getMetaData();
            String dbName = metaData.getDatabaseProductName();
            String version = metaData.getDatabaseProductVersion();

            List<SchemaInfo> schemas = getSchemas(jdbcConn, metaData);

            return new DatabaseMetadata(dbName, version, schemas);
        } catch (SQLException e) {
            log.error("Error getting database metadata: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to retrieve metadata: " + e.getMessage(), e);
        }
    }

    public List<SchemaInfo> listSchemas(UUID connectionId) {
        Optional<DatabaseConnectionModel> connOpt = repository.findById(connectionId);
        if (connOpt.isEmpty()) {
            throw new IllegalArgumentException("Connection not found");
        }

        try (Connection jdbcConn = getJdbcConnection(connOpt.get())) {
            DatabaseMetaData metaData = jdbcConn.getMetaData();
            return getSchemas(jdbcConn, metaData);
        } catch (SQLException e) {
            log.error("Error listing schemas: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to list schemas: " + e.getMessage(), e);
        }
    }

    public List<TableInfo> listTables(UUID connectionId, String schemaName) {
        Optional<DatabaseConnectionModel> connOpt = repository.findById(connectionId);
        if (connOpt.isEmpty()) {
            throw new IllegalArgumentException("Connection not found");
        }

        try (Connection jdbcConn = getJdbcConnection(connOpt.get())) {
            DatabaseMetaData metaData = jdbcConn.getMetaData();
            return getTables(metaData, schemaName);
        } catch (SQLException e) {
            log.error("Error listing tables: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to list tables: " + e.getMessage(), e);
        }
    }

    public List<ColumnInfo> listColumns(UUID connectionId, String schemaName, String tableName) {
        Optional<DatabaseConnectionModel> connOpt = repository.findById(connectionId);
        if (connOpt.isEmpty()) {
            throw new IllegalArgumentException("Connection not found");
        }

        try (Connection jdbcConn = getJdbcConnection(connOpt.get())) {
            DatabaseMetaData metaData = jdbcConn.getMetaData();
            return getColumns(metaData, schemaName, tableName);
        } catch (SQLException e) {
            log.error("Error listing columns: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to list columns: " + e.getMessage(), e);
        }
    }

    // Query Execution
    public QueryResult executeQuery(UUID connectionId, String query, Integer maxRows) {
        Optional<DatabaseConnectionModel> connOpt = repository.findById(connectionId);
        if (connOpt.isEmpty()) {
            throw new IllegalArgumentException("Connection not found");
        }

        long startTime = System.currentTimeMillis();
        DatabaseConnectionModel conn = connOpt.get();

        try (Connection jdbcConn = getJdbcConnection(conn);
             Statement stmt = jdbcConn.createStatement()) {

            if (maxRows != null && maxRows > 0) {
                stmt.setMaxRows(maxRows);
            }

            String queryType = determineQueryType(query);

            if (queryType.equals("SELECT")) {
                return executeSelectQuery(stmt, query, startTime);
            } else {
                return executeUpdateQuery(stmt, query, startTime, queryType);
            }
        } catch (SQLException e) {
            log.error("Error executing query: {}", e.getMessage(), e);
            throw new RuntimeException("Query execution failed: " + e.getMessage(), e);
        }
    }

    // Helper Methods
    private String buildJdbcUrl(String dbType, String host, Integer port, String database) {
        return switch (dbType.toLowerCase()) {
            case "postgresql" -> String.format("jdbc:postgresql://%s:%d/%s", host, port, database);
            case "mysql" -> String.format("jdbc:mysql://%s:%d/%s", host, port, database);
            case "oracle" -> String.format("jdbc:oracle:thin:@%s:%d:%s", host, port, database);
            case "sqlserver" -> String.format("jdbc:sqlserver://%s:%d;databaseName=%s", host, port, database);
            default -> throw new IllegalArgumentException("Unsupported database type: " + dbType);
        };
    }

    private Connection getJdbcConnection(DatabaseConnectionModel conn) throws SQLException {
        return DriverManager.getConnection(conn.getJdbcUrl(), conn.getUsername(), conn.getPassword());
    }
    // List schemas with optional filtering and timeout
    public List<SchemaInfo> listSchemasnew(UUID connectionId) {
        Optional<DatabaseConnectionModel> connOpt = repository.findById(connectionId);
        if (connOpt.isEmpty()) {
            throw new IllegalArgumentException("Connection not found");
        }

        DatabaseConnectionModel conn = connOpt.get();
        try (Connection jdbcConn = getJdbcConnection(conn)) {
            DatabaseMetaData metaData = jdbcConn.getMetaData();
            List<SchemaInfo> schemas = new ArrayList<>();

            log.debug("Fetching schemas for connection: {}", conn.getName());

            try (ResultSet rs = metaData.getSchemas()) {
                while (rs.next()) {
                    String schemaName = rs.getString("TABLE_SCHEM");

                    // Skip system schemas (PostgreSQL / Oracle example)
                    if (schemaName.startsWith("pg_") || schemaName.equalsIgnoreCase("information_schema")
                            || schemaName.equalsIgnoreCase("SYS") || schemaName.equalsIgnoreCase("SYSTEM")) {
                        continue;
                    }

                    // Lazy load: don't fetch tables yet, set null or empty list
                    schemas.add(new SchemaInfo(schemaName, Collections.emptyList()));
                    log.debug("Schema found: {}", schemaName);
                }
            }

            return schemas;
        } catch (SQLException e) {
            log.error("Error listing schemas: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to list schemas: " + e.getMessage(), e);
        }
    }

    private List<SchemaInfo> getSchemas(Connection conn, DatabaseMetaData metaData) throws SQLException {
        List<SchemaInfo> schemas = new ArrayList<>();
        try (ResultSet rs = metaData.getSchemas()) {
            while (rs.next()) {
                String schemaName = rs.getString("TABLE_SCHEM");
                List<TableInfo> tables = getTables(metaData, schemaName);
                schemas.add(new SchemaInfo(schemaName, tables));
            }
        }
        return schemas;
    }

    private List<TableInfo> getTables(DatabaseMetaData metaData, String schemaName) throws SQLException {
        List<TableInfo> tables = new ArrayList<>();
        try (ResultSet rs = metaData.getTables(null, schemaName, "%", new String[]{"TABLE", "VIEW"})) {
            while (rs.next()) {
                String tableName = rs.getString("TABLE_NAME");
                String tableType = rs.getString("TABLE_TYPE");
                List<ColumnInfo> columns = getColumns(metaData, schemaName, tableName);
                tables.add(new TableInfo(tableName, tableType, null, columns));
            }
        }
        return tables;
    }

    private List<ColumnInfo> getColumns(DatabaseMetaData metaData, String schemaName, String tableName) throws SQLException {
        List<ColumnInfo> columns = new ArrayList<>();
        Set<String> primaryKeys = getPrimaryKeys(metaData, schemaName, tableName);

        try (ResultSet rs = metaData.getColumns(null, schemaName, tableName, "%")) {
            while (rs.next()) {
                String columnName = rs.getString("COLUMN_NAME");
                String dataType = rs.getString("TYPE_NAME");
                int nullable = rs.getInt("NULLABLE");
                String defaultValue = rs.getString("COLUMN_DEF");
                boolean isPk = primaryKeys.contains(columnName);

                columns.add(new ColumnInfo(
                        columnName,
                        dataType,
                        nullable == DatabaseMetaData.columnNullable,
                        defaultValue,
                        isPk
                ));
            }
        }
        return columns;
    }

    private Set<String> getPrimaryKeys(DatabaseMetaData metaData, String schemaName, String tableName) throws SQLException {
        Set<String> primaryKeys = new HashSet<>();
        try (ResultSet rs = metaData.getPrimaryKeys(null, schemaName, tableName)) {
            while (rs.next()) {
                primaryKeys.add(rs.getString("COLUMN_NAME"));
            }
        }
        return primaryKeys;
    }

    private String determineQueryType(String query) {
        String trimmed = query.trim().toUpperCase();
        if (trimmed.startsWith("SELECT")) return "SELECT";
        if (trimmed.startsWith("INSERT")) return "INSERT";
        if (trimmed.startsWith("UPDATE")) return "UPDATE";
        if (trimmed.startsWith("DELETE")) return "DELETE";
        if (trimmed.startsWith("CREATE")) return "CREATE";
        if (trimmed.startsWith("ALTER")) return "ALTER";
        if (trimmed.startsWith("DROP")) return "DROP";
        return "OTHER";
    }

    private QueryResult executeSelectQuery(Statement stmt, String query, long startTime) throws SQLException {
        try (ResultSet rs = stmt.executeQuery(query)) {
            ResultSetMetaData rsMetaData = rs.getMetaData();
            int columnCount = rsMetaData.getColumnCount();

            List<String> columns = new ArrayList<>();
            for (int i = 1; i <= columnCount; i++) {
                columns.add(rsMetaData.getColumnName(i));
            }

            List<Map<String, Object>> rows = new ArrayList<>();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    row.put(columns.get(i - 1), rs.getObject(i));
                }
                rows.add(row);
            }

            long executionTime = System.currentTimeMillis() - startTime;
            return new QueryResult(columns, rows, rows.size(), executionTime, "SELECT");
        }
    }

    private QueryResult executeUpdateQuery(Statement stmt, String query, long startTime, String queryType) throws SQLException {
        int affectedRows = stmt.executeUpdate(query);
        long executionTime = System.currentTimeMillis() - startTime;

        return new QueryResult(
                Collections.emptyList(),
                Collections.emptyList(),
                affectedRows,
                executionTime,
                queryType
        );
    }
}