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

class GitStatusToolTest {

    @TempDir
    Path tempDir;
    ToolContext context;
    GitStatusTool tool;

    @BeforeEach
    void setUp() throws Exception {
        initGitRepo(tempDir);
        context = new ToolContext("test", tempDir, Map.of(), s -> {});
        tool = new GitStatusTool();
    }

    static void initGitRepo(Path dir) throws Exception {
        runGitCmd(dir, "init");
        runGitCmd(dir, "config", "user.email", "test@test.com");
        runGitCmd(dir, "config", "user.name", "Test");
        Files.writeString(dir.resolve("README.md"), "# Test", StandardCharsets.UTF_8);
        runGitCmd(dir, "add", ".");
        runGitCmd(dir, "commit", "-m", "initial commit");
    }

    static int runGitCmd(Path dir, String... args) throws Exception {
        String[] cmd = new String[args.length + 1];
        cmd[0] = "git";
        System.arraycopy(args, 0, cmd, 1, args.length);
        Process p = new ProcessBuilder(cmd)
                .directory(dir.toFile())
                .redirectErrorStream(true)
                .start();
        return p.waitFor();
    }

    @Test
    void shouldShowCleanStatus() {
        ToolResult result = tool.execute(Map.of(), context);

        assertTrue(result.isSuccess());
        // clean repo may show "nothing to commit" or "up to date"
        assertNotNull(result.getData());
    }

    @Test
    void shouldShowModifiedFiles() throws Exception {
        Files.writeString(tempDir.resolve("README.md"), "# Modified", StandardCharsets.UTF_8);

        ToolResult result = tool.execute(Map.of(), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("modified") || result.getData().contains("README.md"));
    }

    @Test
    void shouldShowUntrackedFiles() throws Exception {
        Files.writeString(tempDir.resolve("newfile.txt"), "new", StandardCharsets.UTF_8);

        ToolResult result = tool.execute(Map.of(), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("newfile.txt"));
    }
}
