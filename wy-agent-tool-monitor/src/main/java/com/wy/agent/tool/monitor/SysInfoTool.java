package com.wy.agent.tool.monitor;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.io.File;
import java.net.Socket;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gather system information: OS, CPU cores, memory, disk usage.
 */
public class SysInfoTool implements AgentTool {

    @Override
    public String name() { return "sys_info"; }

    @Override
    public String description() {
        return "Show system information including OS, architecture, CPU cores, "
                + "memory usage, disk usage, and Java runtime details.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", new LinkedHashMap<>());
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        Runtime runtime = Runtime.getRuntime();

        StringBuilder sb = new StringBuilder();
        sb.append("OS:   ").append(System.getProperty("os.name"))
                .append(" (").append(System.getProperty("os.version"))
                .append(") ").append(System.getProperty("os.arch")).append("\n");
        sb.append("Java: ").append(System.getProperty("java.version"))
                .append(" (").append(System.getProperty("java.vendor")).append(")\n");
        sb.append("CWD:  ").append(System.getProperty("user.dir")).append("\n");
        sb.append("User: ").append(System.getProperty("user.name")).append("\n");
        sb.append("CPUs: ").append(runtime.availableProcessors()).append(" cores\n");

        long totalMem = runtime.totalMemory();
        long freeMem = runtime.freeMemory();
        long maxMem = runtime.maxMemory();
        sb.append("JVM Memory:\n");
        sb.append("  Allocated: ").append(formatBytes(totalMem)).append("\n");
        sb.append("  Free:      ").append(formatBytes(freeMem)).append("\n");
        sb.append("  Max:       ").append(formatBytes(maxMem)).append("\n");
        sb.append("  Used:      ").append(formatBytes(totalMem - freeMem)).append("\n");

        File[] roots = File.listRoots();
        sb.append("Disks:\n");
        for (File root : roots) {
            long total = root.getTotalSpace();
            long free = root.getFreeSpace();
            long used = total - free;
            sb.append("  ").append(root).append(" ")
                    .append(formatBytes(total)).append(" total, ")
                    .append(formatBytes(used)).append(" used, ")
                    .append(formatBytes(free)).append(" free (")
                    .append(total > 0 ? (used * 100 / total) : 0).append("%)\n");
        }

        return ToolResult.builder().success(true).data(sb.toString()).build();
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }
}
