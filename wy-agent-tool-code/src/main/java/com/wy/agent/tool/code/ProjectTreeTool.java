package com.wy.agent.tool.code;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Show project directory/file structure as an indented tree.
 */
public class ProjectTreeTool implements AgentTool {

    @Override
    public String name() { return "project_tree"; }

    @Override
    public String description() {
        return "Display the project directory structure as a tree. "
                + "Useful for understanding project layout, finding relevant source files, "
                + "and navigating unfamiliar codebases. Shows files and directories with indentation.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("path", Map.of("type", "string",
                "description", "Directory to inspect (relative to CWD, default: .)"));
        props.put("depth", Map.of("type", "integer",
                "description", "Maximum depth to traverse (default: 3, max: 10)"));
        props.put("show_files", Map.of("type", "boolean",
                "description", "Include files in output (default: true)"));
        schema.put("properties", props);
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String pathStr = (String) args.getOrDefault("path", ".");
        int depth = args.containsKey("depth") ? ((Number) args.get("depth")).intValue() : 3;
        boolean showFiles = !Boolean.FALSE.equals(args.get("show_files"));

        if (depth < 1) depth = 1;
        if (depth > 10) depth = 10;

        Path root = context.getWorkingDir().resolve(pathStr).normalize();
        if (!Files.isDirectory(root)) {
            return ToolResult.builder().success(false)
                    .error("Not a directory: " + root).build();
        }

        List<String> lines = new ArrayList<>();
        lines.add(root.getFileName() + "/");

        try {
            collectTree(root, root, "", depth, showFiles, lines);
        } catch (IOException e) {
            return ToolResult.builder().success(false)
                    .error("Failed to read directory: " + e.getMessage()).build();
        }

        return ToolResult.builder().success(true)
                .data(String.join("\n", lines)).build();
    }

    private void collectTree(Path root, Path dir, String prefix, int maxDepth,
                             boolean showFiles, List<String> lines) throws IOException {
        if (prefix.length() / 2 >= maxDepth) return;

        List<Path> entries;
        try (var stream = Files.list(dir)) {
            entries = stream
                    .sorted((a, b) -> {
                        boolean aDir = Files.isDirectory(a);
                        boolean bDir = Files.isDirectory(b);
                        if (aDir && !bDir) return -1;
                        if (!aDir && bDir) return 1;
                        return a.getFileName().toString().compareTo(b.getFileName().toString());
                    })
                    .toList();
        }

        for (int i = 0; i < entries.size(); i++) {
            Path entry = entries.get(i);
            String name = entry.getFileName().toString();
            if (name.startsWith(".")) continue;

            boolean isLast = i == entries.size() - 1;
            String connector = isLast ? "└── " : "├── ";
            boolean isDir = Files.isDirectory(entry);

            if (isDir) {
                lines.add(prefix + connector + name + "/");
                String childPrefix = prefix + (isLast ? "    " : "│   ");
                collectTree(root, entry, childPrefix, maxDepth, showFiles, lines);
            } else if (showFiles) {
                lines.add(prefix + connector + name);
            }
        }
    }
}
