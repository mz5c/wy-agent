package com.wy.agent.tool.k8s;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * View Kubernetes pod logs.
 */
public class K8sLogsTool implements AgentTool {

    @Override
    public String name() { return "k8s_logs"; }

    @Override
    public String description() {
        return "View logs from a Kubernetes pod. Specify the pod name and optionally "
                + "the container name for multi-container pods. Runs 'kubectl logs'.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("pod", Map.of("type", "string", "description", "Pod name (required)"));
        props.put("namespace", Map.of("type", "string",
                "description", "Kubernetes namespace (default: default)"));
        props.put("container", Map.of("type", "string",
                "description", "Container name (for multi-container pods)"));
        props.put("tail", Map.of("type", "integer",
                "description", "Number of recent lines to show (default: 50)"));
        props.put("previous", Map.of("type", "boolean",
                "description", "Show logs from previous terminated container (default: false)"));
        schema.put("properties", props);
        schema.put("required", List.of("pod"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String pod = (String) args.get("pod");
        if (pod == null || pod.isBlank()) {
            return ToolResult.builder().success(false).error("Pod name is required").build();
        }
        String namespace = (String) args.get("namespace");
        String container = (String) args.get("container");
        int tail = args.containsKey("tail") ? ((Number) args.get("tail")).intValue() : 50;
        boolean previous = Boolean.TRUE.equals(args.get("previous"));

        List<String> cmdArgs = new ArrayList<>(List.of("logs"));
        if (namespace != null && !namespace.isBlank()) {
            cmdArgs.add("-n");
            cmdArgs.add(namespace);
        }
        if (container != null && !container.isBlank()) {
            cmdArgs.add("-c");
            cmdArgs.add(container);
        }
        cmdArgs.add("--tail=" + tail);
        if (previous) {
            cmdArgs.add("-p");
        }
        cmdArgs.add(pod);

        return KubectlTool.runKubectl(Path.of(System.getProperty("user.dir")), cmdArgs);
    }
}
