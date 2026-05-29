package com.wy.agent.tool.monitor;

import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SysInfoToolTest {

    ToolContext context;
    SysInfoTool tool;

    @BeforeEach
    void setUp() {
        context = new ToolContext("test", null, Map.of(), s -> {});
        tool = new SysInfoTool();
    }

    @Test
    void shouldShowSystemInfo() {
        ToolResult result = tool.execute(Map.of(), context);

        assertTrue(result.isSuccess());
        String data = result.getData();
        assertTrue(data.contains("OS:"));
        assertTrue(data.contains("Java:"));
        assertTrue(data.contains("CPUs:"));
        assertTrue(data.contains("JVM Memory:"));
        assertTrue(data.contains("Disks:"));
    }
}
