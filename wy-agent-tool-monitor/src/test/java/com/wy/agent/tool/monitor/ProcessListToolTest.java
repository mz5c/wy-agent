package com.wy.agent.tool.monitor;

import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProcessListToolTest {

    ToolContext context;
    ProcessListTool tool;

    @BeforeEach
    void setUp() {
        context = new ToolContext("test", null, Map.of(), s -> {});
        tool = new ProcessListTool();
    }

    @Test
    void shouldListProcesses() {
        ToolResult result = tool.execute(Map.of(), context);

        assertTrue(result.isSuccess());
        String data = result.getData();
        assertTrue(data.contains("PID") && data.contains("CMD"));
    }

    @Test
    void shouldFilterByName() {
        ToolResult result = tool.execute(Map.of("filter", "java"), context);

        assertTrue(result.isSuccess());
        // May or may not match, but should not crash
        assertNotNull(result.getData());
    }

    @Test
    void shouldRespectMaxLimit() {
        ToolResult result = tool.execute(Map.of("max", 5), context);

        assertTrue(result.isSuccess());
        String[] lines = result.getData().split("\n");
        // Header line + processes + blank + summary = max 8
        assertTrue(lines.length <= 8, "Should limit to ~5 processes: " + lines.length);
    }
}
