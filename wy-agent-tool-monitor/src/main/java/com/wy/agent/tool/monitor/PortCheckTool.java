package com.wy.agent.tool.monitor;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Check if a network port is open on a host.
 */
public class PortCheckTool implements AgentTool {

    @Override
    public String name() { return "port_check"; }

    @Override
    public String description() {
        return "Check if a network port is reachable on a given host. "
                + "Useful for verifying if services are running and ports are open.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("host", Map.of("type", "string",
                "description", "Hostname or IP to check (default: localhost)"));
        props.put("port", Map.of("type", "integer",
                "description", "Port number to check (required)"));
        props.put("timeout", Map.of("type", "integer",
                "description", "Connection timeout in milliseconds (default: 3000)"));
        schema.put("properties", props);
        schema.put("required", List.of("port"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        int port;
        try {
            port = ((Number) args.get("port")).intValue();
        } catch (Exception e) {
            return ToolResult.builder().success(false).error("Valid port number is required").build();
        }

        if (port < 1 || port > 65535) {
            return ToolResult.builder().success(false)
                    .error("Port must be between 1 and 65535").build();
        }

        String host = (String) args.getOrDefault("host", "localhost");
        int timeout = args.containsKey("timeout") ? ((Number) args.get("timeout")).intValue() : 3000;

        try (Socket socket = new Socket()) {
            long start = System.currentTimeMillis();
            socket.connect(new InetSocketAddress(host, port), timeout);
            long elapsed = System.currentTimeMillis() - start;

            String result = "Port " + port + " on " + host + " is OPEN (response time: " + elapsed + "ms)";
            return ToolResult.builder().success(true).data(result).build();
        } catch (IOException e) {
            String result = "Port " + port + " on " + host + " is CLOSED or not reachable: " + e.getMessage();
            return ToolResult.builder().success(true).data(result).build();
        }
    }
}
