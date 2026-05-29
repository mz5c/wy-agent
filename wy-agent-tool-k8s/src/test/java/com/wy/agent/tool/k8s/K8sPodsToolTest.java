package com.wy.agent.tool.k8s;

import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class K8sPodsToolTest {

    ToolContext context = new ToolContext("test", null, Map.of(), s -> {});
    K8sPodsTool tool = new K8sPodsTool();

    @Test
    void nameAndDescriptionAreNotEmpty() {
        assertFalse(tool.name().isBlank());
        assertFalse(tool.description().isBlank());
    }

    @Test
    void parametersContainExpectedKeys() {
        Map<String, Object> params = tool.parameters();
        assertTrue(params.containsKey("type"));
        assertTrue(params.containsKey("properties"));
    }

    @Test
    void executeWithoutKubectlReturnsError() {
        // When kubectl is not installed, should return graceful error
        ToolResult result = tool.execute(Map.of(), context);

        assertFalse(result.isSuccess());
        assertNotNull(result.getError());
    }

    @Test
    void executeWithNamespacePassesValidation() {
        ToolResult result = tool.execute(Map.of("namespace", "default"), context);

        assertFalse(result.isSuccess()); // kubectl not available
        // Should not throw NPE or any unexpected error
    }

    @Test
    void executeWithSelectorPassesValidation() {
        ToolResult result = tool.execute(Map.of("selector", "app=test"), context);

        assertFalse(result.isSuccess());
    }

    @Test
    void executeWithWidePassesValidation() {
        ToolResult result = tool.execute(Map.of("wide", true), context);

        assertFalse(result.isSuccess());
    }
}
