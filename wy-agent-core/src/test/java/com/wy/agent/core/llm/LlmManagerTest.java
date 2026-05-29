package com.wy.agent.core.llm;

import com.wy.agent.config.WyAgentConfig;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LlmManagerTest {

    @Test
    void shouldCreateAnthropicModelFromConfig() {
        WyAgentConfig config = new WyAgentConfig();
        config.getLlm().setProvider("anthropic");
        config.getLlm().setApiKey("test-key");
        config.getLlm().setModel("claude-sonnet-4-20250514");

        LlmManager manager = new LlmManager(config.getLlm());
        assertNotNull(manager.getModel());
        assertEquals("anthropic", manager.getProvider());
    }

    @Test
    void shouldThrowForUnknownProvider() {
        WyAgentConfig.LlmConfig cfg = new WyAgentConfig.LlmConfig();
        cfg.setProvider("nonexistent");
        cfg.setApiKey("key");
        assertThrows(IllegalArgumentException.class, () -> new LlmManager(cfg));
    }
}
