package com.wy.agent.tool.git;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Show git log with formatting options.
 */
public class GitLogTool implements AgentTool {

    @Override
    public String name() { return "git_log"; }

    @Override
    public String description() {
        return "Show commit history with optional format control. "
                + "Returns commits with hash, author, date, and message.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("path", Map.of("type", "string",
                "description", "Repository path (relative to CWD, default: .)"));
        props.put("max_count", Map.of("type", "integer",
                "description", "Maximum number of commits to show (default: 10)"));
        props.put("branch", Map.of("type", "string",
                "description", "Branch name (default: current branch)"));
        props.put("format", Map.of("type", "string",
                "description", "Output format: oneline, short, full, or custom (default: oneline)"));
        schema.put("properties", props);
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String pathStr = (String) args.getOrDefault("path", ".");
        int maxCount = args.containsKey("max_count") ? ((Number) args.get("max_count")).intValue() : 10;
        String branch = (String) args.get("branch");
        String format = (String) args.getOrDefault("format", "oneline");

        Path repoPath = context.getWorkingDir().resolve(pathStr).normalize();

        List<String> cmdArgs = new ArrayList<>(List.of("log"));
        cmdArgs.add("--max-count=" + maxCount);

        if ("oneline".equals(format)) {
            cmdArgs.add("--oneline");
        } else if ("short".equals(format)) {
            cmdArgs.add("--format=short");
        } else if ("custom".equals(format)) {
            cmdArgs.add("--format=%h %an %ar: %s");
        }

        if (branch != null && !branch.isBlank()) {
            cmdArgs.add(branch);
        }

        return GitStatusTool.runGit(repoPath, cmdArgs);
    }
}
