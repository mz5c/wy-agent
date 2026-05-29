package com.wy.agent.tool.db;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Execute SQL DML/DDL statements (INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, etc.).
 */
public class DbExecuteTool implements AgentTool {

    @Override
    public String name() { return "db_execute"; }

    @Override
    public String description() {
        return "Execute SQL statements that modify data or schema: INSERT, UPDATE, DELETE, "
                + "CREATE, ALTER, DROP, TRUNCATE. The safety engine will require confirmation "
                + "for DELETE, DROP, TRUNCATE statements. Returns the number of rows affected.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("url", Map.of("type", "string",
                "description", "JDBC connection URL"));
        props.put("user", Map.of("type", "string", "description", "Database username (optional)"));
        props.put("password", Map.of("type", "string", "description", "Database password (optional)"));
        props.put("sql", Map.of("type", "string",
                "description", "SQL statement to execute (INSERT, UPDATE, DELETE, etc.)"));
        schema.put("properties", props);
        schema.put("required", List.of("url", "sql"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String url = (String) args.get("url");
        String sql = (String) args.get("sql");

        if (url == null || url.isBlank()) {
            return ToolResult.builder().success(false).error("JDBC URL is required").build();
        }
        if (sql == null || sql.isBlank()) {
            return ToolResult.builder().success(false).error("SQL statement is required").build();
        }

        String user = (String) args.get("user");
        String password = (String) args.get("password");

        try (Connection conn = (user != null ? DriverManager.getConnection(url, user, password)
                : DriverManager.getConnection(url));
             Statement stmt = conn.createStatement()) {
            boolean isResultSet = stmt.execute(sql);
            if (isResultSet) {
                return ToolResult.builder().success(true)
                        .data("Statement executed, but it returned a result set. Use db_query for SELECT.").build();
            }
            int affected = stmt.getUpdateCount();
            return ToolResult.builder().success(true)
                    .data("Statement executed successfully. " + affected + " row(s) affected.").build();
        } catch (SQLException e) {
            return ToolResult.builder().success(false)
                    .error("Execution failed: " + e.getMessage()).build();
        }
    }
}
