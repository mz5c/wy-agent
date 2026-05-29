package com.wy.agent.tool.k8s;

import com.wy.agent.core.spi.ToolResult;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Shared utility for running kubectl commands.
 */
final class KubectlTool {

    private static final long TIMEOUT_SECONDS = 10;

    private KubectlTool() {}

    static ToolResult runKubectl(Path dir, List<String> args) {
        List<String> cmd = new ArrayList<>();
        cmd.add("kubectl");
        cmd.addAll(args);

        try {
            Process process = new ProcessBuilder(cmd)
                    .directory(dir.toFile())
                    .redirectErrorStream(false)
                    .start();

            boolean finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return ToolResult.builder()
                        .success(false)
                        .error("kubectl command timed out after " + TIMEOUT_SECONDS + "s")
                        .build();
            }

            String stdout = readStream(process.inputReader());
            String stderr = readStream(process.errorReader());
            int exitCode = process.exitValue();

            return ToolResult.builder()
                    .success(exitCode == 0)
                    .data(exitCode == 0 && !stdout.isBlank() ? stdout
                            : exitCode == 0 ? "(empty output)" : "")
                    .error(exitCode != 0 && !stderr.isBlank() ? stderr
                            : exitCode != 0 && !stdout.isBlank() ? stdout
                            : exitCode != 0 ? "kubectl exited with code " + exitCode
                            : null)
                    .exitCode(exitCode)
                    .build();
        } catch (IOException e) {
            if (e.getMessage().contains("Cannot run program")) {
                return ToolResult.builder()
                        .success(false)
                        .error("kubectl not found. Install kubectl or check your PATH.")
                        .build();
            }
            return ToolResult.builder()
                    .success(false)
                    .error("kubectl command failed: " + e.getMessage())
                    .build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ToolResult.builder()
                    .success(false)
                    .error("kubectl command interrupted")
                    .build();
        }
    }

    static String readStream(BufferedReader reader) throws IOException {
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            if (sb.length() > 0) sb.append("\n");
            sb.append(line);
        }
        return sb.toString();
    }
}
