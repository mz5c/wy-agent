package com.wy.agent.tool.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HttpToolTest {

    private HttpServer server;
    private int port;
    private ToolContext context;
    private HttpTool tool;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/get", exchange -> {
            String resp = "Hello, GET!";
            exchange.sendResponseHeaders(200, resp.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp.getBytes(StandardCharsets.UTF_8));
            }
        });
        server.createContext("/post", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String resp = "Received: " + body;
            exchange.sendResponseHeaders(200, resp.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp.getBytes(StandardCharsets.UTF_8));
            }
        });
        server.createContext("/status", exchange -> {
            int code = Integer.parseInt(exchange.getRequestURI().getQuery().replace("code=", ""));
            exchange.sendResponseHeaders(code, -1);
        });
        server.createContext("/headers", exchange -> {
            String ua = exchange.getRequestHeaders().getFirst("X-Custom");
            String resp = "UA: " + ua;
            exchange.sendResponseHeaders(200, resp.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp.getBytes(StandardCharsets.UTF_8));
            }
        });
        server.setExecutor(null);
        server.start();

        port = server.getAddress().getPort();
        context = new ToolContext("test", null, Map.of(), s -> {});
        tool = new HttpTool();
    }

    @AfterEach
    void tearDown() {
        if (server != null) server.stop(0);
    }

    @Test
    void shouldSendGetRequest() {
        ToolResult result = tool.execute(Map.of("url", "http://localhost:" + port + "/get"), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("Hello, GET!"));
        assertTrue(result.getData().contains("Status: 200"));
    }

    @Test
    void shouldSendPostRequest() {
        ToolResult result = tool.execute(Map.of(
                "url", "http://localhost:" + port + "/post",
                "method", "POST",
                "body", "test data"
        ), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("Received: test data"));
    }

    @Test
    void shouldSendCustomHeaders() {
        ToolResult result = tool.execute(Map.of(
                "url", "http://localhost:" + port + "/headers",
                "headers", Map.of("X-Custom", "my-agent")
        ), context);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("my-agent"));
    }

    @Test
    void shouldRequireUrl() {
        ToolResult result = tool.execute(Map.of(), context);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("URL is required"));
    }

    @Test
    void shouldHandle404() {
        ToolResult result = tool.execute(Map.of(
                "url", "http://localhost:" + port + "/status?code=404"
        ), context);

        // 404 returns success (data), just status != 500
        assertTrue(result.isSuccess());
        assertTrue(result.getData().contains("Status: 404"));
    }

    @Test
    void shouldHandleConnectionRefused() {
        ToolResult result = tool.execute(Map.of(
                "url", "http://localhost:19999/get",
                "timeout", 2
        ), context);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("failed") || result.getError().contains("refused")
                || result.getError().contains("timeout") || result.getError().contains("unreachable"));
    }
}
