package com.wy.agent.tool.db;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Show table schema (columns, types, nullable, defaults).
 */
public class DbSchemaTool implements AgentTool {

    @Override
    public String name() { return "db_schema"; }

    @Override
    public String description() {
        return "Show the schema of a database table including column names, data types, "
                + "nullable status, default values, and primary key information.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("url", Map.of("type", "string", "description", "JDBC connection URL"));
        props.put("user", Map.of("type", "string", "description", "Database username (optional)"));
        props.put("password", Map.of("type", "string", "description", "Database password (optional)"));
        props.put("table", Map.of("type", "string", "description", "Table name to describe"));
        schema.put("properties", props);
        schema.put("required", List.of("url", "table"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String url = (String) args.get("url");
        String table = (String) args.get("table");

        if (url == null || url.isBlank()) {
            return ToolResult.builder().success(false).error("JDBC URL is required").build();
        }
        if (table == null || table.isBlank()) {
            return ToolResult.builder().success(false).error("Table name is required").build();
        }

        String user = (String) args.get("user");
        String password = (String) args.get("password");

        try (Connection conn = (user != null ? DriverManager.getConnection(url, user, password)
                : DriverManager.getConnection(url))) {
            DatabaseMetaData meta = conn.getMetaData();

            StringBuilder sb = new StringBuilder();
            sb.append("Table: ").append(table).append("\n\n");
            sb.append("COLUMN            TYPE           NULL  DEFAULT           PK\n");
            sb.append("----------------  -------------  ----  ----------------  --\n");

            // Get primary keys
            java.util.Set<String> pkColumns = new java.util.HashSet<>();
            try (ResultSet pkRs = meta.getPrimaryKeys(null, null, table)) {
                while (pkRs.next()) {
                    pkColumns.add(pkRs.getString("COLUMN_NAME"));
                }
            }

            // Get columns
            try (ResultSet rs = meta.getColumns(null, null, table, "%")) {
                boolean found = false;
                while (rs.next()) {
                    String colName = rs.getString("COLUMN_NAME");
                    String colType = rs.getString("TYPE_NAME");
                    int colSize = rs.getInt("COLUMN_SIZE");
                    String nullable = rs.getString("IS_NULLABLE");
                    String def = rs.getString("COLUMN_DEF");
                    boolean isPk = pkColumns.contains(colName);

                    sb.append(String.format("%-16s %-14s  %-4s  %-16s  %s",
                            colName,
                            colSize > 0 ? colType + "(" + colSize + ")" : colType,
                            "YES".equals(nullable) ? "Y" : "N",
                            def != null ? def : "",
                            isPk ? "PK" : ""));
                    sb.append("\n");
                    found = true;
                }
                if (!found) {
                    sb.append("(table not found or no columns)");
                }
            }

            return ToolResult.builder().success(true).data(sb.toString()).build();
        } catch (SQLException e) {
            return ToolResult.builder().success(false)
                    .error("Failed to get schema: " + e.getMessage()).build();
        }
    }
}
