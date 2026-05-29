package com.wy.agent.core.safety;

import com.wy.agent.config.WyAgentConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SafetyEngineTest {

    private SafetyEngine engine;

    @BeforeEach
    void setUp() {
        WyAgentConfig config = new WyAgentConfig();
        config.getSafety().setMode("normal");
        config.getSafety().setWhitelist(List.of("ls", "git status"));
        config.getSafety().setBlacklist(List.of("rm -rf /"));
        engine = new SafetyEngine(config.getSafety());
    }

    @Test
    void shouldAutoApproveWhitelistedCommand() {
        SafetyDecision decision = engine.evaluate("ls -la");
        assertEquals(RiskLevel.LOW, decision.getRiskLevel());
        assertTrue(decision.isAllowed());
        assertFalse(decision.isConfirmationRequired());
    }

    @Test
    void shouldRequireConfirmationForGraylistCommand() {
        SafetyDecision decision = engine.evaluate("rm -rf ./target");
        assertEquals(RiskLevel.MEDIUM, decision.getRiskLevel());
        assertTrue(decision.isConfirmationRequired());
    }

    @Test
    void shouldBlockBlacklistedCommand() {
        SafetyDecision decision = engine.evaluate("rm -rf /");
        assertEquals(RiskLevel.HIGH, decision.getRiskLevel());
        assertFalse(decision.isAllowed());
    }

    @Test
    void shouldBeConservativeByDefault() {
        SafetyDecision decision = engine.evaluate("curl http://unknown-site.com");
        assertEquals(RiskLevel.MEDIUM, decision.getRiskLevel());
        assertTrue(decision.isConfirmationRequired());
    }
}
