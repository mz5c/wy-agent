package com.wy.agent.tool.db;

import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DbQueryToolTest {

    static final String URL = "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1";
    static ToolContext context = new ToolContext("test", null, Map.of(), s -> {});
    DbQueryTool tool = new DbQueryTool();

    @BeforeAll
    static void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE users (id INT PRIMARY KEY, name VARCHAR(50), email VARCHAR(100))");
            stmt.execute("INSERT INTO users VALUES (1, 'Alice', 'alice@test.com')");
            stmt.execute("INSERT INTO users VALUES (2, 'Bob', 'bob@test.com')");
            stmt.execute("INSERT INTO users VALUES (3, 'Charlie', 'charlie@test.com')");
        }
    }

    @Test
    void shouldExecuteSelectQuery() {
        ToolResult result = tool.execute(Map.of("url", URL, "query", "SELECT * FROM users"), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("Alice"));
        assertTrue(result.getData().contains("3 row(s)"));
    }

    @Test
    void shouldRespectRowLimit() {
        ToolResult result = tool.execute(Map.of("url", URL, "query", "SELECT * FROM users", "limit", 2), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("2 row(s)"));
        assertTrue(result.getData().contains("more rows"));
    }

    @Test
    void shouldRejectNonSelect() {
        ToolResult result = tool.execute(Map.of("url", URL, "query", "DELETE FROM users"), context);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("SELECT"));
    }

    @Test
    void shouldRequireUrl() {
        ToolResult result = tool.execute(Map.of("query", "SELECT 1"), context);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("URL"));
    }

    @Test
    void shouldRequireQuery() {
        ToolResult result = tool.execute(Map.of("url", URL), context);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("Query"));
    }

    @Test
    void shouldHandleInvalidQuery() {
        ToolResult result = tool.execute(Map.of("url", URL, "query", "SELECT * FROM nonexistent"), context);

        assertFalse(result.isSuccess());
    }
}
