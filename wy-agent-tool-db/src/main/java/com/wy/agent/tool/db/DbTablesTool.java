package com.wy.agent.tool.db;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * List database tables and views.
 */
public class DbTablesTool implements AgentTool {

    @Override
    public String name() { return "db_tables"; }

    @Override
    public String description() {
        return "List all tables and views in a database. Provide JDBC connection details "
                + "to get the list of available tables with their types and schemas.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("url", Map.of("type", "string", "description", "JDBC connection URL"));
        props.put("user", Map.of("type", "string", "description", "Database username (optional)"));
        props.put("password", Map.of("type", "string", "description", "Database password (optional)"));
        props.put("schema", Map.of("type", "string",
                "description", "Schema/filter pattern (optional, database-specific)"));
        schema.put("properties", props);
        schema.put("required", List.of("url"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String url = (String) args.get("url");
        if (url == null || url.isBlank()) {
            return ToolResult.builder().success(false).error("JDBC URL is required").build();
        }

        String user = (String) args.get("user");
        String password = (String) args.get("password");
        String schema = (String) args.get("schema");

        try (Connection conn = (user != null ? DriverManager.getConnection(url, user, password)
                : DriverManager.getConnection(url))) {
            DatabaseMetaData meta = conn.getMetaData();

            StringBuilder sb = new StringBuilder();
            if (schema != null) {
                sb.append("Schema: ").append(schema).append("\n");
            }
            sb.append("Database: ").append(conn.getCatalog()).append("\n");
            sb.append("Driver: ").append(meta.getDriverName()).append(" ")
                    .append(meta.getDriverVersion()).append("\n\n");

            List<String> tableTypes = List.of("TABLE", "VIEW");
            try (ResultSet rs = meta.getTables(null, schema, "%", tableTypes.toArray(new String[0]))) {
                sb.append("TABLE TYPE\n");
                sb.append("----- ----\n");
                boolean found = false;
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    String tableType = rs.getString("TABLE_TYPE");
                    sb.append(tableName).append("  ").append(tableType).append("\n");
                    found = true;
                }
                if (!found) {
                    sb.append("(no tables found)");
                }
            }

            return ToolResult.builder().success(true).data(sb.toString()).build();
        } catch (SQLException e) {
            return ToolResult.builder().success(false)
                    .error("Failed to list tables: " + e.getMessage()).build();
        }
    }
}
