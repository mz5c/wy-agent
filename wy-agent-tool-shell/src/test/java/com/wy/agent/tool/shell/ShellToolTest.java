package com.wy.agent.tool.shell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShellToolTest {

    @Test
    void shouldReturnCorrectMetadata() {
        ShellTool tool = new ShellTool();
        assertEquals("shell", tool.name());
        assertNotNull(tool.description());
        assertNotNull(tool.parameters());
    }
}
