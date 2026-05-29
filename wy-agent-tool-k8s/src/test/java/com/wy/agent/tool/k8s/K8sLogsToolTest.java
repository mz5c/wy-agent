package com.wy.agent.tool.k8s;

import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class K8sLogsToolTest {

    ToolContext context = new ToolContext("test", null, Map.of(), s -> {});
    K8sLogsTool tool = new K8sLogsTool();

    @Test
    void nameAndDescriptionAreNotEmpty() {
        assertFalse(tool.name().isBlank());
        assertFalse(tool.description().isBlank());
    }

    @Test
    void requiresPodName() {
        ToolResult result = tool.execute(Map.of(), context);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("Pod name"));
    }

    @Test
    void rejectsBlankPodName() {
        ToolResult result = tool.execute(Map.of("pod", "  "), context);

        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("Pod name"));
    }

    @Test
    void executeWithValidPodButNoKubectlReturnsError() {
        ToolResult result = tool.execute(Map.of("pod", "my-pod"), context);

        assertFalse(result.isSuccess());
        // Should not throw NPE — either kubectl not found or cluster unavailable
    }

    @Test
    void executeWithAllParamsPassesValidation() {
        ToolResult result = tool.execute(Map.of(
                "pod", "my-pod",
                "namespace", "default",
                "container", "app",
                "tail", 100,
                "previous", true
        ), context);

        assertFalse(result.isSuccess());
    }

    @Test
    void parametersContainExpectedKeys() {
        Map<String, Object> params = tool.parameters();
        assertTrue(params.containsKey("type"));
        assertTrue(params.containsKey("properties"));
    }
}
