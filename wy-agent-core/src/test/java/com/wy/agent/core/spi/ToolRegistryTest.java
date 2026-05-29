package com.wy.agent.core.spi;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ToolRegistryTest {

    @Test
    void shouldReturnEmptyRegistryWhenNoToolsOnClasspath() {
        ToolRegistry registry = new ToolRegistry();
        List<AgentTool> tools = registry.getAllTools();
        assertNotNull(tools);
        assertTrue(tools.isEmpty());
    }

    @Test
    void shouldFindToolByName() {
        ToolRegistry registry = new ToolRegistry();
        assertTrue(registry.getTool("non_existent").isEmpty());
    }
}
