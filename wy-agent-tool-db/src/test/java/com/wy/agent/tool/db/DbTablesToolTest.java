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

class DbTablesToolTest {

    static final String URL = "jdbc:h2:mem:tables_test;DB_CLOSE_DELAY=-1";
    ToolContext context = new ToolContext("test", null, Map.of(), s -> {});
    DbTablesTool tool = new DbTablesTool();

    @BeforeAll
    static void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE test_table (id INT)");
            stmt.execute("CREATE VIEW test_view AS SELECT 1");
        }
    }

    @Test
    void shouldListTables() {
        ToolResult result = tool.execute(Map.of("url", URL), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("TEST_TABLE"));
    }

    @Test
    void shouldRequireUrl() {
        ToolResult result = tool.execute(Map.of(), context);
        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("URL"));
    }
}
