package com.wy.agent.tool.monitor;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * List running processes using ProcessHandle API (Java 9+).
 */
public class ProcessListTool implements AgentTool {

    @Override
    public String name() { return "process_list"; }

    @Override
    public String description() {
        return "List running system processes with PID, name, and command. "
                + "Optionally filter by name and limit results.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("filter", Map.of("type", "string",
                "description", "Filter processes by name containing this text (optional)"));
        props.put("max", Map.of("type", "integer",
                "description", "Maximum number of processes to return (default: 30)"));
        schema.put("properties", props);
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String filter = (String) args.get("filter");
        int max = args.containsKey("max") ? ((Number) args.get("max")).intValue() : 30;

        StringBuilder sb = new StringBuilder();
        sb.append("PID  CMD\n");

        long count = ProcessHandle.allProcesses()
                .filter(handle -> {
                    if (filter == null || filter.isBlank()) return true;
                    return handle.info().command().orElse("").contains(filter)
                            || handle.info().commandLine().orElse("").contains(filter);
                })
                .limit(max)
                .peek(handle -> {
                    long pid = handle.pid();
                    String cmd = handle.info().command().orElse(handle.info().commandLine()
                            .map(s -> s.length() > 80 ? s.substring(0, 80) + "..." : s)
                            .orElse("-"));
                    sb.append(pid).append("  ").append(cmd).append("\n");
                })
                .count();

        if (count == 0) {
            sb.append("(no matching processes)");
        } else {
            sb.append("\n").append(count).append(" process(es)");
            if (filter != null) sb.append(" matching \"").append(filter).append("\"");
        }

        return ToolResult.builder().success(true).data(sb.toString()).build();
    }
}
