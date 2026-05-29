package com.wy.agent.tool.db;

import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DbExecuteToolTest {

    static final String URL = "jdbc:h2:mem:testexec;DB_CLOSE_DELAY=-1";
    ToolContext context = new ToolContext("test", null, Map.of(), s -> {});
    DbExecuteTool tool = new DbExecuteTool();

    @Test
    void shouldExecuteDmlStatements() throws Exception {
        // Setup
        try (var conn = java.sql.DriverManager.getConnection(URL);
             var stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS items (id INT PRIMARY KEY, name VARCHAR(50))");
        }

        // Insert
        ToolResult result = tool.execute(Map.of("url", URL, "sql", "INSERT INTO items VALUES (1, 'test')"), context);
        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("1 row(s) affected"));
    }

    @Test
    void shouldRequireUrl() {
        ToolResult result = tool.execute(Map.of("sql", "SELECT 1"), context);
        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("URL"));
    }

    @Test
    void shouldRequireSql() {
        ToolResult result = tool.execute(Map.of("url", URL), context);
        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("SQL"));
    }

    @Test
    void shouldHandleInvalidSql() {
        ToolResult result = tool.execute(Map.of("url", URL, "sql", "INVALID SQL"), context);
        assertFalse(result.isSuccess());
    }
}
