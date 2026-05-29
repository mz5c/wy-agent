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

class CodeSearchToolTest {

    @TempDir
    Path tempDir;
    ToolContext context;
    CodeSearchTool tool;

    @BeforeEach
    void setUp() throws Exception {
        // Create test files
        Files.writeString(tempDir.resolve("Hello.java"), """
                package com.example;
                public class Hello {
                    public static void main(String[] args) {
                        System.out.println("Hello, World!");
                    }
                }
                """, StandardCharsets.UTF_8);

        Files.writeString(tempDir.resolve("Util.java"), """
                package com.example.util;
                public class Util {
                    public static int add(int a, int b) {
                        return a + b;
                    }
                }
                """, StandardCharsets.UTF_8);

        Files.writeString(tempDir.resolve("README.md"), """
                # Hello
                This is a test project.
                """, StandardCharsets.UTF_8);

        Files.createDirectory(tempDir.resolve("target"));
        Files.writeString(tempDir.resolve("target/Build.class"), "binary data", StandardCharsets.UTF_8);

        context = new ToolContext("test", tempDir, Map.of(), s -> {});
        tool = new CodeSearchTool();
    }

    @Test
    void shouldFindPatternInJavaFiles() {
        ToolResult result = tool.execute(Map.of("pattern", "Hello"), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("Hello.java"));
        assertTrue(result.getData().contains("Hello"));
    }

    @Test
    void shouldFilterByFilePattern() {
        ToolResult result = tool.execute(Map.of(
                "pattern", "Hello",
                "file_pattern", "*.md"
        ), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("README.md"));
        assertFalse(result.getData().contains("Hello.java"));
    }

    @Test
    void shouldLimitResults() {
        ToolResult result = tool.execute(Map.of(
                "pattern", "public",
                "max_results", 1
        ), context);

        assertTrue(result.isSuccess());
        assertEquals(1, countMatches(result.getData()));
    }

    @Test
    void shouldReportNoMatches() {
        ToolResult result = tool.execute(Map.of("pattern", "NonExistentPatternXYZ"), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("No matches found"));
    }

    @Test
    void shouldRequirePattern() {
        ToolResult result = tool.execute(Map.of(), context);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("pattern is required"));
    }

    @Test
    void shouldSkipBuildDir() {
        ToolResult result = tool.execute(Map.of("pattern", "binary"), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("No matches"));
    }

    @Test
    void shouldSupportLiteralSearch() throws Exception {
        Files.writeString(tempDir.resolve("test.txt"), "foo.bar[0] + baz", StandardCharsets.UTF_8);

        ToolResult result = tool.execute(Map.of(
                "pattern", "foo.bar",
                "literal", true
        ), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("test.txt"));
    }

    @Test
    void shouldHandleRegexPattern() {
        ToolResult result = tool.execute(Map.of(
                "pattern", "System\\.out\\.println",
                "file_pattern", "*.java"
        ), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("Hello.java"));
    }

    private static int countMatches(String data) {
        if (data == null) return 0;
        String[] lines = data.split("\n");
        int count = 0;
        for (String line : lines) {
            if (line.matches("^\\d+ match\\(es\\).*")) {
                String num = line.split(" ")[0];
                return Integer.parseInt(num);
            }
        }
        return lines.length - 1; // subtract summary line
    }
}
