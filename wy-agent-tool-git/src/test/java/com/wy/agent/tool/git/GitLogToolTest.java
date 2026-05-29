package com.wy.agent.tool.git;

import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GitLogToolTest {

    @TempDir
    Path tempDir;
    ToolContext context;
    GitLogTool tool;

    @BeforeEach
    void setUp() throws Exception {
        GitStatusToolTest.initGitRepo(tempDir);
        context = new ToolContext("test", tempDir, Map.of(), s -> {});
        tool = new GitLogTool();
    }

    @Test
    void shouldShowCommitLog() {
        ToolResult result = tool.execute(Map.of(), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("initial commit"));
    }

    @Test
    void shouldRespectMaxCount() throws Exception {
        // Make additional commits
        for (int i = 0; i < 5; i++) {
            String content = "commit " + i;
            var path = tempDir.resolve("file" + i + ".txt");
            java.nio.file.Files.writeString(path, content);
            GitStatusToolTest.runGitCmd(tempDir, "add", ".");
            GitStatusToolTest.runGitCmd(tempDir, "commit", "-m", "commit " + i);
        }

        ToolResult result = tool.execute(Map.of("max_count", 3), context);

        assertTrue(result.isSuccess());
        String[] lines = result.getData().split("\n");
        assertTrue(lines.length <= 4); // 3 commits + possible blank line
    }

    @Test
    void shouldSupportFormats() {
        ToolResult result = tool.execute(Map.of("format", "short"), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("initial commit"));
    }
}
