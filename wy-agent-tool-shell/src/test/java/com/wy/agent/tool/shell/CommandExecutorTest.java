package com.wy.agent.tool.shell;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class CommandExecutorTest {

    @Test
    void shouldExecuteSimpleCommand() {
        CommandExecutor executor = new CommandExecutor();
        ShellResult result = executor.execute("echo hello", Path.of("."));
        assertTrue(result.isSuccess());
        assertEquals("hello\n", result.getStdout());
    }

    @Test
    void shouldCaptureStderr() {
        CommandExecutor executor = new CommandExecutor();
        ShellResult result = executor.execute("ls /nonexistent_path_xyz", Path.of("."));
        assertFalse(result.isSuccess());
        assertNotNull(result.getStderr());
    }

    @Test
    void shouldRespectWorkingDirectory(@TempDir Path tempDir) throws Exception {
        Path subdir = tempDir.resolve("sub");
        java.nio.file.Files.createDirectory(subdir);
        CommandExecutor executor = new CommandExecutor();
        ShellResult result = executor.execute("pwd", subdir);
        assertTrue(result.getStdout().trim().endsWith("sub"));
    }
}
