package com.wy.agent.tool.file;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class FileReadTool implements AgentTool {
    @Override
    public String name() { return "file_read"; }

    @Override
    public String description() {
        return "Read the contents of a file at the given path. "
                + "Returns the file content as text. Path is relative to working directory.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("path", Map.of("type", "string", "description", "File path (relative to CWD)"));
        schema.put("properties", props);
        schema.put("required", java.util.List.of("path"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String pathStr = (String) args.get("path");
        if (pathStr == null || pathStr.isBlank()) {
            return ToolResult.builder().success(false).error("Path is required").build();
        }
        Path resolved = context.getWorkingDir().resolve(pathStr).normalize();
        if (!resolved.startsWith(context.getWorkingDir().normalize())) {
            return ToolResult.builder().success(false).error("Path traversal detected: " + pathStr).build();
        }
        try {
            String content = Files.readString(resolved, StandardCharsets.UTF_8);
            return ToolResult.builder().success(true).data(content).build();
        } catch (IOException e) {
            return ToolResult.builder().success(false).error("Failed to read file: " + e.getMessage()).build();
        }
    }
}
