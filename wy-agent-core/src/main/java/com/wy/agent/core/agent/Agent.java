package com.wy.agent.core.agent;

import com.wy.agent.core.llm.LlmManager;
import com.wy.agent.core.safety.RiskLevel;
import com.wy.agent.core.safety.SafetyDecision;
import com.wy.agent.core.safety.SafetyEngine;
import com.wy.agent.core.session.Message;
import com.wy.agent.core.session.SessionManager;
import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolRegistry;
import com.wy.agent.core.spi.ToolResult;
import com.wy.agent.core.spi.ToolSpecAdapter;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class Agent {
    private static final Logger log = LoggerFactory.getLogger(Agent.class);
    static final int MAX_TOOL_ITERATIONS = 10;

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

    public AgentResponse process(String userInput) {
        sessionManager.append(Message.userMessage(userInput));

        if (llmManager == null || !llmManager.isAvailable()) {
            String msg = "[wy-agent] Received: " + userInput;
            sessionManager.append(Message.assistantMessage(msg));
            return new AgentResponse(msg, false, null);
        }

        ChatLanguageModel model = llmManager.getModel();
        List<ToolSpecification> toolSpecs = toolRegistry.getAllTools().stream()
                .map(ToolSpecAdapter::toToolSpec)
                .collect(Collectors.toList());

        List<ChatMessage> messages = toLangChainMessages(sessionManager.getHistory());

        for (int i = 0; i < MAX_TOOL_ITERATIONS; i++) {
            Response<AiMessage> response = model.generate(messages, toolSpecs);
            AiMessage aiMessage = response.content();
            messages.add(aiMessage);
            sessionManager.append(toWyMessage(aiMessage));

            if (!aiMessage.hasToolExecutionRequests()) {
                String text = aiMessage.text() != null ? aiMessage.text() : "";
                return new AgentResponse(text, false, null);
            }

            for (ToolExecutionRequest request : aiMessage.toolExecutionRequests()) {
                AgentResponse result = executeTool(request, toolSpecs);
                if (result != null && result.isRequiresConfirmation()) {
                    return result;
                }
                if (result != null) {
                    messages.add(new ToolExecutionResultMessage(
                            request.id(), request.name(), result.getMessage()));
                    sessionManager.append(Message.toolMessage(result.getMessage()));
                }
            }
        }

        String msg = "Reached maximum tool iterations (" + MAX_TOOL_ITERATIONS + ") without final response.";
        sessionManager.append(Message.assistantMessage(msg));
        return new AgentResponse(msg, false, null);
    }

    private AgentResponse executeTool(ToolExecutionRequest request, List<ToolSpecification> toolSpecs) {
        Optional<AgentTool> toolOpt = toolRegistry.getTool(request.name());
        if (toolOpt.isEmpty()) {
            String error = "Unknown tool: " + request.name();
            log.warn(error);
            return new AgentResponse(error, false, null);
        }

        AgentTool tool = toolOpt.get();
        Map<String, Object> args = parseJsonArgs(request.arguments());

        if ("shell".equals(tool.name()) && args.containsKey("command")) {
            String command = (String) args.get("command");
            SafetyDecision decision = safetyEngine.evaluate(command);
            if (!decision.isAllowed()) {
                String msg = "Blocked: " + decision.getReason();
                log.warn(msg);
                return new AgentResponse(msg, false, null);
            }
            if (decision.isConfirmationRequired()) {
                String desc = tool.name() + "(" + request.arguments() + ")";
                return new AgentResponse("Requires confirmation: " + desc, true, desc);
            }
        }

        ToolContext ctx = new ToolContext(
                sessionManager.getSessionId(),
                Path.of(System.getProperty("user.dir")),
                Map.of(),
                log::debug
        );

        long start = System.currentTimeMillis();
        try {
            ToolResult toolResult = tool.execute(args, ctx);
            long elapsed = System.currentTimeMillis() - start;
            String resultText = toolResult.isSuccess()
                    ? toolResult.getData()
                    : "Error: " + toolResult.getError();
            log.debug("Tool {} executed in {}ms: {}", request.name(), elapsed,
                    toolResult.isSuccess() ? "success" : "failure");
            return new AgentResponse(resultText, false, null);
        } catch (Exception e) {
            log.error("Tool {} threw exception: {}", request.name(), e.getMessage());
            return new AgentResponse("Error: " + e.getMessage(), false, null);
        }
    }

    private List<ChatMessage> toLangChainMessages(List<Message> history) {
        List<ChatMessage> result = new ArrayList<>();
        for (Message msg : history) {
            switch (msg.getRole()) {
                case USER -> result.add(new UserMessage(msg.getContent()));
                case ASSISTANT -> result.add(AiMessage.from(msg.getContent()));
                case SYSTEM -> result.add(new SystemMessage(msg.getContent()));
                case TOOL -> result.add(new UserMessage("[Tool result] " + msg.getContent()));
            }
        }
        return result;
    }

    private Message toWyMessage(AiMessage aiMsg) {
        String text = aiMsg.text() != null ? aiMsg.text() : "";
        if (aiMsg.hasToolExecutionRequests()) {
            List<String> calls = aiMsg.toolExecutionRequests().stream()
                    .map(r -> r.name() + "(" + r.arguments() + ")")
                    .collect(Collectors.toList());
            text = (text.isEmpty() ? "" : text + "\n") + "Tool calls: " + String.join(", ", calls);
        }
        return Message.assistantMessage(text);
    }

    static Map<String, Object> parseJsonArgs(String json) {
        if (json == null || json.isBlank()) return Map.of();
        json = json.trim();
        if (json.startsWith("{") && json.endsWith("}")) {
            json = json.substring(1, json.length() - 1).trim();
        }
        if (json.isEmpty()) return Map.of();

        Map<String, Object> result = new LinkedHashMap<>();
        int i = 0;
        while (i < json.length()) {
            while (i < json.length() && ", \t\n\r".indexOf(json.charAt(i)) >= 0) i++;
            if (i >= json.length() || json.charAt(i) != '"') break;
            i++;
            StringBuilder key = new StringBuilder();
            while (i < json.length() && json.charAt(i) != '"') {
                if (json.charAt(i) == '\\') { i++; if (i < json.length()) key.append(json.charAt(i++)); }
                else key.append(json.charAt(i++));
            }
            if (i >= json.length()) break;
            i++;
            while (i < json.length() && ": \t\n\r".indexOf(json.charAt(i)) >= 0) i++;
            if (i >= json.length()) break;

            Object value = parseJsonPrimitive(json, i);
            if (value instanceof ParseResult pr) {
                result.put(key.toString(), pr.value);
                i = pr.nextIndex;
            } else {
                break;
            }
        }
        return result;
    }

    private static ParseResult parseJsonPrimitive(String json, int start) {
        int i = start;
        while (i < json.length() && ", \t\n\r".indexOf(json.charAt(i)) >= 0) i++;
        if (i >= json.length()) return null;

        if (json.charAt(i) == '"') {
            i++;
            StringBuilder val = new StringBuilder();
            while (i < json.length() && json.charAt(i) != '"') {
                if (json.charAt(i) == '\\') { i++; if (i < json.length()) val.append(json.charAt(i++)); }
                else val.append(json.charAt(i++));
            }
            if (i >= json.length()) return null;
            return new ParseResult(i + 1, val.toString());
        }

        if (json.charAt(i) == '-' || Character.isDigit(json.charAt(i))) {
            int numStart = i;
            if (json.charAt(i) == '-') i++;
            while (i < json.length() && (Character.isDigit(json.charAt(i)) || json.charAt(i) == '.')) i++;
            String numStr = json.substring(numStart, i);
            return new ParseResult(i, numStr.contains(".")
                    ? (Object) Double.valueOf(numStr) : Integer.valueOf(numStr));
        }

        if (json.startsWith("true", i)) return new ParseResult(i + 4, true);
        if (json.startsWith("false", i)) return new ParseResult(i + 5, false);
        if (json.startsWith("null", i)) return new ParseResult(i + 4, null);

        return null;
    }

    private static class ParseResult {
        final int nextIndex;
        final Object value;
        ParseResult(int nextIndex, Object value) { this.nextIndex = nextIndex; this.value = value; }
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
