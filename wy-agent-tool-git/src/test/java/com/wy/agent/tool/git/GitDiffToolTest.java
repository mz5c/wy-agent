package com.wy.agent.tool.git;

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

class GitDiffToolTest {

    @TempDir
    Path tempDir;
    ToolContext context;
    GitDiffTool tool;

    @BeforeEach
    void setUp() throws Exception {
        GitStatusToolTest.initGitRepo(tempDir);
        context = new ToolContext("test", tempDir, Map.of(), s -> {});
        tool = new GitDiffTool();
    }

    @Test
    void shouldShowUnstagedChanges() throws Exception {
        Files.writeString(tempDir.resolve("README.md"), "# Modified content", StandardCharsets.UTF_8);

        ToolResult result = tool.execute(Map.of(), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("Modified") || result.getData().contains("README"));
    }

    @Test
    void shouldShowEmptyDiffForCleanRepo() {
        ToolResult result = tool.execute(Map.of(), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData() == null || result.getData().isEmpty()
                || result.getData().contains("No changes"));
    }

    @Test
    void shouldShowStagedDiff() throws Exception {
        Files.writeString(tempDir.resolve("README.md"), "# Staged change", StandardCharsets.UTF_8);
        GitStatusToolTest.runGitCmd(tempDir, "add", "README.md");

        ToolResult result = tool.execute(Map.of("staged", true), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("Staged") || result.getData().contains("README"));
    }

    @Test
    void shouldShowDiffStats() throws Exception {
        Files.writeString(tempDir.resolve("README.md"), "# Stats test", StandardCharsets.UTF_8);

        ToolResult result = tool.execute(Map.of("stat", true), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("README.md") || result.getData().contains("1 file"));
    }

    @Test
    void shouldShowDiffBetweenRefs() throws Exception {
        Files.writeString(tempDir.resolve("new.txt"), "new file", StandardCharsets.UTF_8);
        GitStatusToolTest.runGitCmd(tempDir, "add", ".");
        GitStatusToolTest.runGitCmd(tempDir, "commit", "-m", "second commit");

        ToolResult result = tool.execute(Map.of("from", "HEAD~1", "to", "HEAD"), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("new.txt") || result.getData().contains("new file"));
    }
}
