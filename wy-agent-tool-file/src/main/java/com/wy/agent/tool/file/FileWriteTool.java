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

public class FileWriteTool implements AgentTool {
    @Override
    public String name() { return "file_write"; }

    @Override
    public String description() {
        return "Write content to a file. Creates parent directories if needed. "
                + "Overwrites existing file. Path is relative to working directory.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("path", Map.of("type", "string", "description", "File path to write"));
        props.put("content", Map.of("type", "string", "description", "Content to write"));
        schema.put("properties", props);
        schema.put("required", java.util.List.of("path", "content"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String pathStr = (String) args.get("path");
        String content = (String) args.get("content");
        if (pathStr == null || pathStr.isBlank()) {
            return ToolResult.builder().success(false).error("Path is required").build();
        }
        Path resolved = context.getWorkingDir().resolve(pathStr).normalize();
        if (!resolved.startsWith(context.getWorkingDir().normalize())) {
            return ToolResult.builder().success(false).error("Path traversal detected: " + pathStr).build();
        }
        try {
            Files.createDirectories(resolved.getParent());
            Files.writeString(resolved, content != null ? content : "", StandardCharsets.UTF_8);
            return ToolResult.builder().success(true).data("Written " + resolved).build();
        } catch (IOException e) {
            return ToolResult.builder().success(false).error("Failed to write file: " + e.getMessage()).build();
        }
    }
}
