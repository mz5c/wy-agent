package com.wy.agent.core.agent;

import com.wy.agent.config.WyAgentConfig;
import com.wy.agent.core.safety.SafetyEngine;
import com.wy.agent.core.session.SessionManager;
import com.wy.agent.core.spi.ToolRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class AgentTest {

    @Test
    void shouldInitializeWithAllComponents(@TempDir Path tempDir) {
        WyAgentConfig config = new WyAgentConfig();
        SafetyEngine safety = new SafetyEngine(config.getSafety());
        SessionManager session = new SessionManager(tempDir.resolve("session.json"), 100);
        ToolRegistry registry = new ToolRegistry();

        Agent agent = new Agent(safety, session, registry);
        assertNotNull(agent);
    }
}
