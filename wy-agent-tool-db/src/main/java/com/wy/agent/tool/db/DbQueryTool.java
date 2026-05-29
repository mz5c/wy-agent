package com.wy.agent.tool.db;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Execute SQL SELECT queries against a database.
 */
public class DbQueryTool implements AgentTool {

    @Override
    public String name() { return "db_query"; }

    @Override
    public String description() {
        return "Execute SQL SELECT queries and return results as formatted text. "
                + "Provide JDBC connection details (url, user, password) and a SELECT statement. "
                + "Only SELECT queries are allowed through this tool.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("url", Map.of("type", "string",
                "description", "JDBC connection URL (e.g. jdbc:h2:~/test, jdbc:mysql://localhost:3306/db)"));
        props.put("user", Map.of("type", "string", "description", "Database username (optional)"));
        props.put("password", Map.of("type", "string", "description", "Database password (optional)"));
        props.put("query", Map.of("type", "string", "description", "SELECT SQL query to execute"));
        props.put("limit", Map.of("type", "integer",
                "description", "Maximum number of rows to return (default: 50)"));
        schema.put("properties", props);
        schema.put("required", List.of("url", "query"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String url = (String) args.get("url");
        String query = (String) args.get("query");

        if (url == null || url.isBlank()) {
            return ToolResult.builder().success(false).error("JDBC URL is required").build();
        }
        if (query == null || query.isBlank()) {
            return ToolResult.builder().success(false).error("Query is required").build();
        }
        if (!query.trim().toUpperCase().startsWith("SELECT")) {
            return ToolResult.builder().success(false)
                    .error("Only SELECT queries are allowed via db_query. " +
                            "Use db_execute for DML/DDL statements.").build();
        }

        String user = (String) args.get("user");
        String password = (String) args.get("password");
        int limit = args.containsKey("limit") ? ((Number) args.get("limit")).intValue() : 50;

        try (Connection conn = (user != null ? DriverManager.getConnection(url, user, password)
                : DriverManager.getConnection(url));
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            ResultSetMetaData meta = rs.getMetaData();
            int columnCount = meta.getColumnCount();

            List<String> headers = new ArrayList<>();
            for (int i = 1; i <= columnCount; i++) {
                headers.add(meta.getColumnLabel(i));
            }

            List<List<String>> rows = new ArrayList<>();
            int count = 0;
            while (count < limit && rs.next()) {
                List<String> row = new ArrayList<>();
                for (int i = 1; i <= columnCount; i++) {
                    row.add(rs.getString(i) != null ? rs.getString(i) : "NULL");
                }
                rows.add(row);
                count++;
            }

            // Check if more rows exist
            boolean hasMore = rs.next();

            // Build output
            StringBuilder sb = new StringBuilder();
            sb.append("| ");
            for (int i = 0; i < headers.size(); i++) {
                sb.append(headers.get(i));
                if (i < headers.size() - 1) sb.append(" | ");
            }
            sb.append(" |\n");

            sb.append("|");
            for (int i = 0; i < headers.size(); i++) {
                sb.append("---|");
            }
            sb.append("\n");

            for (List<String> row : rows) {
                sb.append("| ");
                for (int i = 0; i < row.size(); i++) {
                    sb.append(row.get(i));
                    if (i < row.size() - 1) sb.append(" | ");
                }
                sb.append(" |\n");
            }

            sb.append("\n").append(rows.size()).append(" row(s)");
            if (hasMore) sb.append(" (more rows available, limit=" + limit + ")");

            return ToolResult.builder().success(true).data(sb.toString()).build();
        } catch (SQLException e) {
            return ToolResult.builder().success(false)
                    .error("Query failed: " + e.getMessage()).build();
        }
    }
}
