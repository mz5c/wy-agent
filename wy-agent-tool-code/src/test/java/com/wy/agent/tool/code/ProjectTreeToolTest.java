package com.wy.agent.tool.code;

import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProjectTreeToolTest {

    @TempDir
    Path tempDir;
    ToolContext context;
    ProjectTreeTool tool;

    @BeforeEach
    void setUp() throws Exception {
        Files.createDirectories(tempDir.resolve("src/main/java/com/example"));
        Files.createDirectories(tempDir.resolve("src/test/java/com/example"));
        Files.createDirectories(tempDir.resolve("docs"));
        Files.createDirectories(tempDir.resolve(".git"));

        Files.writeString(tempDir.resolve("pom.xml"), "<project/>", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve("src/main/java/com/example/App.java"), "class App {}", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve("src/main/java/com/example/Util.java"), "class Util {}", StandardCharsets.UTF_8);

        context = new ToolContext("test", tempDir, Map.of(), s -> {});
        tool = new ProjectTreeTool();
    }

    @Test
    void shouldShowTreeStructure() {
        ToolResult result = tool.execute(Map.of("depth", 2), context);

        assertTrue(result.isSuccess());
        String output = result.getData();
        assertTrue(output.contains("src/"));
        assertTrue(output.contains("docs/"));
        assertTrue(output.contains("pom.xml"));
    }

    @Test
    void shouldRespectDepth() {
        ToolResult result = tool.execute(Map.of("depth", 1), context);

        assertTrue(result.isSuccess());
        String output = result.getData();
        assertTrue(output.contains("src/"));
        // Should not show nested content when depth=1
        String[] lines = output.split("\n");
        boolean hasNested = false;
        for (String line : lines) {
            if (line.contains(".java")) hasNested = true;
        }
        assertFalse(hasNested);
    }

    @Test
    void shouldSkipDotDirectories() {
        ToolResult result = tool.execute(Map.of("depth", 3), context);

        assertTrue(result.isSuccess());
        assertFalse(result.getData().contains(".git/"));
    }

    @Test
    void shouldHideFilesWhenRequested() {
        ToolResult result = tool.execute(Map.of("show_files", false), context);

        assertTrue(result.isSuccess());
        String output = result.getData();
        assertFalse(output.contains("pom.xml"));
    }

    @Test
    void shouldReportErrorForInvalidPath() {
        ToolResult result = tool.execute(Map.of("path", "/nonexistent"), context);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("Not a directory"));
    }

    @Test
    void shouldDefaultToCurrentDirectory() {
        ToolResult result = tool.execute(Map.of("depth", 1), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("src/"));
        assertTrue(result.getData().contains("docs/"));
    }
}
