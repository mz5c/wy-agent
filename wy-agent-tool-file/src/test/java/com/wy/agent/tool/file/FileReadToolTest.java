package com.wy.agent.tool.file;

import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class FileReadToolTest {

    @Test
    void shouldReadFileContent(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("test.txt");
        Files.writeString(file, "hello world");
        FileReadTool tool = new FileReadTool();
        assertEquals("file_read", tool.name());
        ToolContext ctx = new ToolContext("test", tempDir, Map.of(), null);
        ToolResult result = tool.execute(Map.of("path", "test.txt"), ctx);
        assertTrue(result.isSuccess());
        assertEquals("hello world", result.getData());
    }

    @Test
    void shouldReturnErrorForNonexistentFile(@TempDir Path tempDir) {
        FileReadTool tool = new FileReadTool();
        ToolContext ctx = new ToolContext("test", tempDir, Map.of(), null);
        ToolResult result = tool.execute(Map.of("path", "nonexistent.txt"), ctx);
        assertFalse(result.isSuccess());
    }
}
