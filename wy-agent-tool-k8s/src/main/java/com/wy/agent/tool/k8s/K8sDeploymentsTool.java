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
 * List Kubernetes deployments.
 */
public class K8sDeploymentsTool implements AgentTool {

    @Override
    public String name() { return "k8s_deployments"; }

    @Override
    public String description() {
        return "List Kubernetes deployments in a namespace. "
                + "Shows desired, current, up-to-date, available replicas, and age. "
                + "Runs 'kubectl get deployments'.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("namespace", Map.of("type", "string",
                "description", "Kubernetes namespace (default: all namespaces)"));
        props.put("wide", Map.of("type", "boolean",
                "description", "Show detailed output (default: false)"));
        schema.put("properties", props);
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String namespace = (String) args.get("namespace");
        boolean wide = Boolean.TRUE.equals(args.get("wide"));

        List<String> cmdArgs = new ArrayList<>(List.of("get", "deployments"));
        if (namespace != null && !namespace.isBlank()) {
            cmdArgs.add("-n");
            cmdArgs.add(namespace);
        } else {
            cmdArgs.add("-A");
        }
        if (wide) {
            cmdArgs.add("-o");
            cmdArgs.add("wide");
        }

        return KubectlTool.runKubectl(Path.of(System.getProperty("user.dir")), cmdArgs);
    }
}
