package com.wy.agent.tool.monitor;

import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PortCheckToolTest {

    ToolContext context;
    PortCheckTool tool;

    @BeforeEach
    void setUp() {
        context = new ToolContext("test", null, Map.of(), s -> {});
        tool = new PortCheckTool();
    }

    @Test
    void shouldRequirePort() {
        ToolResult result = tool.execute(Map.of(), context);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("port"));
    }

    @Test
    void shouldRejectInvalidPort() {
        ToolResult result = tool.execute(Map.of("port", 99999), context);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("between"));
    }

    @Test
    void shouldReportClosedPort() {
        ToolResult result = tool.execute(Map.of(
                "port", 1,
                "host", "localhost",
                "timeout", 500
        ), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("CLOSED"));
    }
}
