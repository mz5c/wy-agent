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

class DbSchemaToolTest {

    static final String URL = "jdbc:h2:mem:schema_test;DB_CLOSE_DELAY=-1";
    ToolContext context = new ToolContext("test", null, Map.of(), s -> {});
    DbSchemaTool tool = new DbSchemaTool();

    @BeforeAll
    static void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE test_schema ("
                    + "id INT PRIMARY KEY, "
                    + "name VARCHAR(100) NOT NULL DEFAULT '', "
                    + "age INT NULL)");
        }
    }

    @Test
    void shouldShowTableSchema() {
        ToolResult result = tool.execute(Map.of("url", URL, "table", "TEST_SCHEMA"), context);

        assertTrue(result.isSuccess());
        String data = result.getData();
        assertTrue(data.contains("ID"));
        assertTrue(data.contains("NAME"));
        assertTrue(data.contains("AGE"));
        assertTrue(data.contains("PK")); // primary key indicator
    }

    @Test
    void shouldRequireUrl() {
        ToolResult result = tool.execute(Map.of("table", "test"), context);
        assertFalse(result.isSuccess());
    }

    @Test
    void shouldRequireTableName() {
        ToolResult result = tool.execute(Map.of("url", URL), context);
        assertFalse(result.isSuccess());
    }
}
