package com.wy.agent.tool.git;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Show git status with structured output.
 */
public class GitStatusTool implements AgentTool {

    @Override
    public String name() { return "git_status"; }

    @Override
    public String description() {
        return "Show the current git status of the repository. "
                + "Returns staged, unstaged, and untracked file changes.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("path", Map.of("type", "string",
                "description", "Repository path (relative to CWD, default: .)"));
        schema.put("properties", props);
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String pathStr = (String) args.getOrDefault("path", ".");
        Path repoPath = context.getWorkingDir().resolve(pathStr).normalize();
        return runGit(repoPath, List.of("status"));
    }

    static ToolResult runGit(Path dir, List<String> args) {
        List<String> cmd = new ArrayList<>();
        cmd.add("git");
        cmd.addAll(args);

        try {
            Process process = new ProcessBuilder(cmd)
                    .directory(dir.toFile())
                    .redirectErrorStream(false)
                    .start();

            String stdout = readStream(process.inputReader());
            String stderr = readStream(process.errorReader());
            int exitCode = process.waitFor();

            return ToolResult.builder()
                    .success(exitCode == 0)
                    .data(exitCode == 0 ? stdout : "")
                    .error(exitCode != 0 ? stderr : stderr.isBlank() ? null : stderr)
                    .exitCode(exitCode)
                    .build();
        } catch (IOException | InterruptedException e) {
            return ToolResult.builder()
                    .success(false)
                    .error("Git command failed: " + e.getMessage())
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
