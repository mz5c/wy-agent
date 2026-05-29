package com.wy.agent.tool.shell;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * Executes shell commands in the local system.
 */
public class CommandExecutor {
    private static final Logger log = LoggerFactory.getLogger(CommandExecutor.class);
    private static final long TIMEOUT_SECONDS = 60;

    public ShellResult execute(String command, Path workingDir) {
        long start = System.currentTimeMillis();
        try {
            ProcessBuilder pb = new ProcessBuilder("bash", "-c", command)
                    .directory(workingDir.toFile())
                    .redirectErrorStream(false);
            Process process = pb.start();
            boolean finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new ShellResult(-1, "", "Command timed out after " + TIMEOUT_SECONDS + "s");
            }
            String stdout = readStream(process.getInputStream());
            String stderr = readStream(process.getErrorStream());
            int exitCode = process.exitValue();
            long duration = System.currentTimeMillis() - start;
            log.debug("Command completed in {}ms (exit={}): {}", duration, exitCode, command);
            return new ShellResult(exitCode, stdout, stderr);
        } catch (IOException e) {
            log.error("Failed to execute command: {}", command, e);
            return new ShellResult(-1, "", "IO error: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new ShellResult(-1, "", "Command interrupted");
        }
    }

    private String readStream(InputStream stream) throws IOException {
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = stream.read(buffer)) != -1) {
            result.write(buffer, 0, n);
        }
        return result.toString(StandardCharsets.UTF_8);
    }
}
