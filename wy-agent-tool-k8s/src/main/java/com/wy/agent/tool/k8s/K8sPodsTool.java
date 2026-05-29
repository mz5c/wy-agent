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
 * List Kubernetes pods.
 */
public class K8sPodsTool implements AgentTool {

    @Override
    public String name() { return "k8s_pods"; }

    @Override
    public String description() {
        return "List Kubernetes pods in a namespace. Shows pod name, status, restarts, and age. "
                + "Runs 'kubectl get pods'. Requires kubectl to be installed and configured.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("namespace", Map.of("type", "string",
                "description", "Kubernetes namespace (default: all namespaces)"));
        props.put("selector", Map.of("type", "string",
                "description", "Label selector filter (e.g. app=myapp)"));
        props.put("wide", Map.of("type", "boolean",
                "description", "Show detailed output with node/IP (default: false)"));
        schema.put("properties", props);
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String namespace = (String) args.get("namespace");
        String selector = (String) args.get("selector");
        boolean wide = Boolean.TRUE.equals(args.get("wide"));

        List<String> cmdArgs = new ArrayList<>(List.of("get", "pods"));
        if (namespace != null && !namespace.isBlank()) {
            cmdArgs.add("-n");
            cmdArgs.add(namespace);
        } else {
            cmdArgs.add("-A");
        }
        if (selector != null && !selector.isBlank()) {
            cmdArgs.add("--selector=" + selector);
        }
        if (wide) {
            cmdArgs.add("-o");
            cmdArgs.add("wide");
        }

        return KubectlTool.runKubectl(Path.of(System.getProperty("user.dir")), cmdArgs);
    }
}
