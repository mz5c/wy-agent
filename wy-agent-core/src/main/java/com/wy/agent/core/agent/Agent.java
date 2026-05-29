package com.wy.agent.core.agent;

import com.wy.agent.core.llm.LlmManager;
import com.wy.agent.core.safety.SafetyEngine;
import com.wy.agent.core.session.Message;
import com.wy.agent.core.session.SessionManager;
import com.wy.agent.core.spi.ToolRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Agent {
    private static final Logger log = LoggerFactory.getLogger(Agent.class);

    private final SafetyEngine safetyEngine;
    private final SessionManager sessionManager;
    private final ToolRegistry toolRegistry;
    private volatile LlmManager llmManager;

    public Agent(SafetyEngine safetyEngine, SessionManager sessionManager,
                 ToolRegistry toolRegistry) {
        this.safetyEngine = safetyEngine;
        this.sessionManager = sessionManager;
        this.toolRegistry = toolRegistry;
    }

    public void setLlmManager(LlmManager llmManager) {
        this.llmManager = llmManager;
    }

    public SafetyEngine getSafetyEngine() { return safetyEngine; }
    public SessionManager getSessionManager() { return sessionManager; }
    public ToolRegistry getToolRegistry() { return toolRegistry; }
    public LlmManager getLlmManager() { return llmManager; }

    /**
     * Process user input — runs sync for now.
     * TODO(P1): Integrate LLM tool calling loop
     */
    public AgentResponse process(String userInput) {
        sessionManager.append(Message.userMessage(userInput));
        String response = "[wy-agent] Received: " + userInput;
        sessionManager.append(Message.assistantMessage(response));
        return new AgentResponse(response, false, null);
    }

    public static class AgentResponse {
        private final String message;
        private final boolean requiresConfirmation;
        private final String pendingAction;

        public AgentResponse(String message, boolean requiresConfirmation,
                             String pendingAction) {
            this.message = message;
            this.requiresConfirmation = requiresConfirmation;
            this.pendingAction = pendingAction;
        }

        public String getMessage() { return message; }
        public boolean isRequiresConfirmation() { return requiresConfirmation; }
        public String getPendingAction() { return pendingAction; }
    }
}
