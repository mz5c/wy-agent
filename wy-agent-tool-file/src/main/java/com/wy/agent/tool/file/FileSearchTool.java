package com.wy.agent.tool.file;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class FileSearchTool implements AgentTool {
    @Override
    public String name() { return "file_search"; }

    @Override
    public String description() {
        return "Search for files matching a glob pattern. "
                + "Pattern examples: \"**/*.java\", \"src/**/*.xml\". "
                + "Searches recursively from the working directory.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("pattern", Map.of("type", "string", "description", "Glob pattern to search"));
        props.put("maxResults", Map.of("type", "integer", "description", "Max results (default 50)"));
        schema.put("properties", props);
        schema.put("required", java.util.List.of("pattern"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String pattern = (String) args.get("pattern");
        int maxResults = args.containsKey("maxResults") ? ((Number) args.get("maxResults")).intValue() : 50;
        if (pattern == null || pattern.isBlank()) {
            return ToolResult.builder().success(false).error("Pattern is required").build();
        }
        try {
            Path base = context.getWorkingDir().normalize();
            PathMatcher matcher = base.getFileSystem().getPathMatcher("glob:" + pattern);
            List<String> results = new ArrayList<>();
            try (Stream<Path> stream = Files.walk(base)) {
                stream.filter(p -> matcher.matches(base.relativize(p)))
                      .limit(maxResults)
                      .forEach(p -> results.add(base.relativize(p).toString()));
            }
            if (results.isEmpty()) {
                return ToolResult.builder().success(true).data("No files matching: " + pattern).build();
            }
            return ToolResult.builder().success(true).data(String.join("\n", results)).build();
        } catch (IOException e) {
            return ToolResult.builder().success(false).error("Search failed: " + e.getMessage()).build();
        }
    }
}
