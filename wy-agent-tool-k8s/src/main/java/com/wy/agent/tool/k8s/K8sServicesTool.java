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
 * List Kubernetes services.
 */
public class K8sServicesTool implements AgentTool {

    @Override
    public String name() { return "k8s_services"; }

    @Override
    public String description() {
        return "List Kubernetes services in a namespace. Shows service name, type, cluster IP, "
                + "external IP, port mappings, and age. Runs 'kubectl get services'.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("namespace", Map.of("type", "string",
                "description", "Kubernetes namespace (default: all namespaces)"));
        schema.put("properties", props);
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String namespace = (String) args.get("namespace");

        List<String> cmdArgs = new ArrayList<>(List.of("get", "services"));
        if (namespace != null && !namespace.isBlank()) {
            cmdArgs.add("-n");
            cmdArgs.add(namespace);
        } else {
            cmdArgs.add("-A");
        }

        return KubectlTool.runKubectl(Path.of(System.getProperty("user.dir")), cmdArgs);
    }
}
