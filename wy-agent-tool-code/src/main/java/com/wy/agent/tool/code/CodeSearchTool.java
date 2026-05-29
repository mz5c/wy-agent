package com.wy.agent.tool.code;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Search code by text pattern with file filtering. Supports regex and literal search modes.
 */
public class CodeSearchTool implements AgentTool {

    @Override
    public String name() { return "code_search"; }

    @Override
    public String description() {
        return "Search for text or code patterns in project files. Supports regex and literal search, "
                + "file pattern filtering (e.g. *.java, *.ts), and max results limit. "
                + "Returns matching file paths, line numbers, and line content.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("pattern", Map.of("type", "string",
                "description", "Search pattern (regex or literal text)"));
        props.put("path", Map.of("type", "string",
                "description", "Directory to search in (relative to CWD, default: .)"));
        props.put("file_pattern", Map.of("type", "string",
                "description", "Glob pattern to filter files (e.g. *.java, *.{java,ts,js})"));
        props.put("max_results", Map.of("type", "integer",
                "description", "Maximum number of matches to return (default: 50)"));
        props.put("literal", Map.of("type", "boolean",
                "description", "If true, treat pattern as literal text instead of regex (default: false)"));
        schema.put("properties", props);
        schema.put("required", List.of("pattern"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String pattern = (String) args.get("pattern");
        if (pattern == null || pattern.isBlank()) {
            return ToolResult.builder().success(false).error("Search pattern is required").build();
        }

        String pathStr = (String) args.getOrDefault("path", ".");
        String filePattern = (String) args.get("file_pattern");
        int maxResults = args.containsKey("max_results") ? ((Number) args.get("max_results")).intValue() : 50;
        boolean literal = Boolean.TRUE.equals(args.get("literal"));

        Pattern regex;
        try {
            regex = literal ? Pattern.compile(Pattern.quote(pattern)) : Pattern.compile(pattern);
        } catch (PatternSyntaxException e) {
            return ToolResult.builder().success(false).error("Invalid regex pattern: " + e.getMessage()).build();
        }

        Path searchDir = context.getWorkingDir().resolve(pathStr).normalize();

        List<String> matches = new ArrayList<>();
        int[] count = {0};

        try {
            Files.walkFileTree(searchDir, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    try {
                        if (Files.isHidden(file) || !Files.isReadable(file)) {
                            return FileVisitResult.CONTINUE;
                        }
                    } catch (IOException e) {
                        return FileVisitResult.CONTINUE;
                    }
                    String fileName = file.getFileName().toString();
                    if (filePattern != null && !matchesGlob(fileName, filePattern)) {
                        return FileVisitResult.CONTINUE;
                    }

                    try (var lines = Files.lines(file, StandardCharsets.UTF_8)) {
                        var iterator = lines.iterator();
                        int lineNum = 0;
                        while (iterator.hasNext() && count[0] < maxResults) {
                            lineNum++;
                            String line = iterator.next();
                            if (regex.matcher(line).find()) {
                                String relPath = searchDir.relativize(file).toString();
                                matches.add(relPath + ":" + lineNum + ": " + line.trim());
                                count[0]++;
                            }
                        }
                    } catch (IOException ignored) {
                        // skip unreadable files
                    }
                    return count[0] >= maxResults
                            ? FileVisitResult.TERMINATE
                            : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    String dirName = dir.getFileName().toString();
                    if (dirName.startsWith(".") || dirName.equals("node_modules")
                            || dirName.equals("target") || dirName.equals("build")
                            || dirName.equals(".git")) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            return ToolResult.builder().success(false).error("Search failed: " + e.getMessage()).build();
        }

        if (matches.isEmpty()) {
            return ToolResult.builder().success(true).data("No matches found for pattern: " + pattern).build();
        }

        String result = matches.size() + " match(es) for \"" + pattern + "\":\n" + String.join("\n", matches);
        return ToolResult.builder().success(true).data(result).build();
    }

    private static boolean matchesGlob(String fileName, String glob) {
        if (glob.startsWith("*.")) {
            String ext = glob.substring(1); // e.g. ".java"
            return fileName.endsWith(ext);
        }
        String regex = globToRegex(glob);
        return fileName.matches(regex);
    }

    private static String globToRegex(String glob) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < glob.length(); i++) {
            char c = glob.charAt(i);
            switch (c) {
                case '*' -> sb.append(".*");
                case '?' -> sb.append(".");
                case '.' -> sb.append("\\.");
                case '{' -> { int end = glob.indexOf('}', i);
                    if (end > i) { sb.append("(?:"); } else { sb.append("\\{"); } }
                case ',' -> { if (i > 0 && glob.indexOf('{') < i && glob.indexOf('}') > i) {
                    sb.append("|"); } else { sb.append(","); } }
                case '}' -> { if (sb.charAt(sb.length()-1) == '(') { sb.setCharAt(sb.length()-1, '[');
                    sb.append("]"); } else { sb.append(")"); } }
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
