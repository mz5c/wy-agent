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
 * Show git diff for staged/unstaged changes or between commits.
 */
public class GitDiffTool implements AgentTool {

    @Override
    public String name() { return "git_diff"; }

    @Override
    public String description() {
        return "Show file changes (diff) in the repository. Can show unstaged (default), "
                + "staged, or between any two commits/branches.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("path", Map.of("type", "string",
                "description", "Repository path (relative to CWD, default: .)"));
        props.put("staged", Map.of("type", "boolean",
                "description", "Show staged changes (--cached) instead of unstaged (default: false)"));
        props.put("from", Map.of("type", "string",
                "description", "Source ref for diff between two refs (e.g. branch name or commit hash)"));
        props.put("to", Map.of("type", "string",
                "description", "Target ref for diff between two refs (default: HEAD when from is set)"));
        props.put("file", Map.of("type", "string",
                "description", "Limit diff to a specific file path"));
        props.put("stat", Map.of("type", "boolean",
                "description", "Show stats instead of full diff (default: false)"));
        schema.put("properties", props);
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String pathStr = (String) args.getOrDefault("path", ".");
        boolean staged = Boolean.TRUE.equals(args.get("staged"));
        String from = (String) args.get("from");
        String to = (String) args.get("to");
        String file = (String) args.get("file");
        boolean stat = Boolean.TRUE.equals(args.get("stat"));

        Path repoPath = context.getWorkingDir().resolve(pathStr).normalize();

        List<String> cmdArgs = new ArrayList<>();
        cmdArgs.add("diff");

        if (stat) {
            cmdArgs.add("--stat");
        }

        if (staged) {
            cmdArgs.add("--cached");
        }

        if (from != null && !from.isBlank()) {
            cmdArgs.add(from);
            if (to != null && !to.isBlank()) {
                cmdArgs.add(to);
            }
        }

        if (file != null && !file.isBlank()) {
            cmdArgs.add("--");
            cmdArgs.add(file);
        }

        return GitStatusTool.runGit(repoPath, cmdArgs);
    }
}
