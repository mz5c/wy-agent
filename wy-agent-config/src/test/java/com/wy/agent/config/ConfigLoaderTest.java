package com.wy.agent.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConfigLoaderTest {

    @Test
    void shouldLoadDefaultConfigWhenNoFilesExist() {
        ConfigLoader loader = new ConfigLoader();
        WyAgentConfig config = loader.load();
        assertNotNull(config);
        assertEquals("anthropic", config.getLlm().getProvider());
        assertEquals("normal", config.getSafety().getMode());
        assertTrue(config.getSession().isAutoSave());
    }

    @Test
    void shouldResolveEnvironmentVariableInApiKey() {
        ConfigLoader loader = new ConfigLoader();
        WyAgentConfig config = loader.load();
        String apiKey = config.getLlm().getApiKey();
        assertNotNull(apiKey);
    }
}
