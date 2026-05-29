package com.wy.agent.tool.file;

import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class FileWriteToolTest {

    @Test
    void shouldWriteFileContent(@TempDir Path tempDir) throws Exception {
        FileWriteTool tool = new FileWriteTool();
        assertEquals("file_write", tool.name());
        ToolContext ctx = new ToolContext("test", tempDir, Map.of(), null);
        Path target = tempDir.resolve("output.txt");
        ToolResult result = tool.execute(Map.of("path", "output.txt", "content", "written content"), ctx);
        assertTrue(result.isSuccess());
        assertEquals("written content", Files.readString(target));
    }
}
