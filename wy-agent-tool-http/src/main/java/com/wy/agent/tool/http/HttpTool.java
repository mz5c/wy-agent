package com.wy.agent.tool.http;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Send HTTP requests (GET, POST, PUT, DELETE, PATCH, HEAD).
 */
public class HttpTool implements AgentTool {

    @Override
    public String name() { return "http_request"; }

    @Override
    public String description() {
        return "Send HTTP requests to remote servers. Supports GET, POST, PUT, DELETE, PATCH, HEAD. "
                + "Configure with URL, method, headers, body, and timeout. Returns status code, headers, and body.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("url", Map.of("type", "string",
                "description", "Request URL (required)"));
        props.put("method", Map.of("type", "string",
                "description", "HTTP method: GET, POST, PUT, DELETE, PATCH, HEAD (default: GET)"));
        props.put("headers", Map.of("type", "object",
                "description", "HTTP headers as key-value pairs (optional)"));
        props.put("body", Map.of("type", "string",
                "description", "Request body for POST/PUT/PATCH (optional)"));
        props.put("timeout", Map.of("type", "integer",
                "description", "Request timeout in seconds (default: 30)"));
        props.put("follow_redirects", Map.of("type", "boolean",
                "description", "Whether to follow redirects (default: true)"));
        schema.put("properties", props);
        schema.put("required", List.of("url"));
        return schema;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String url = (String) args.get("url");
        if (url == null || url.isBlank()) {
            return ToolResult.builder().success(false).error("URL is required").build();
        }

        String method = ((String) args.getOrDefault("method", "GET")).toUpperCase();
        int timeout = args.containsKey("timeout") ? ((Number) args.get("timeout")).intValue() : 30;
        boolean followRedirects = !Boolean.FALSE.equals(args.get("follow_redirects"));
        String body = (String) args.get("body");

        try {
            HttpClient.Builder clientBuilder = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(timeout));

            if (!followRedirects) {
                clientBuilder.followRedirects(HttpClient.Redirect.NEVER);
            } else {
                clientBuilder.followRedirects(HttpClient.Redirect.NORMAL);
            }

            HttpClient client = clientBuilder.build();

            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(timeout));

            Map<String, Object> headers = (Map<String, Object>) args.get("headers");
            if (headers != null) {
                for (Map.Entry<String, Object> entry : headers.entrySet()) {
                    requestBuilder.header(entry.getKey(), entry.getValue().toString());
                }
            }

            switch (method) {
                case "GET" -> requestBuilder.GET();
                case "DELETE" -> requestBuilder.DELETE();
                case "HEAD" -> requestBuilder.method("HEAD", HttpRequest.BodyPublishers.noBody());
                case "POST" -> requestBuilder.POST(body != null
                        ? HttpRequest.BodyPublishers.ofString(body)
                        : HttpRequest.BodyPublishers.noBody());
                case "PUT" -> requestBuilder.PUT(body != null
                        ? HttpRequest.BodyPublishers.ofString(body)
                        : HttpRequest.BodyPublishers.noBody());
                case "PATCH" -> requestBuilder.method("PATCH", body != null
                        ? HttpRequest.BodyPublishers.ofString(body)
                        : HttpRequest.BodyPublishers.noBody());
                default -> {
                    return ToolResult.builder().success(false)
                            .error("Unsupported method: " + method).build();
                }
            }

            HttpResponse<String> response = client.send(requestBuilder.build(),
                    HttpResponse.BodyHandlers.ofString());

            StringBuilder sb = new StringBuilder();
            sb.append("Status: ").append(response.statusCode()).append("\n");
            sb.append("Headers:\n");
            response.headers().map().forEach((key, values) -> {
                for (String value : values) {
                    sb.append("  ").append(key).append(": ").append(value).append("\n");
                }
            });
            String responseBody = response.body();
            if (responseBody != null && !responseBody.isBlank()) {
                sb.append("Body:\n").append(responseBody);
            }

            return ToolResult.builder()
                    .success(response.statusCode() < 500)
                    .data(sb.toString())
                    .build();
        } catch (Exception e) {
            return ToolResult.builder().success(false)
                    .error("HTTP request failed: " + e.getMessage()).build();
        }
    }
}
