package com.wy.agent.core.agent;

import com.wy.agent.config.WyAgentConfig;
import com.wy.agent.core.llm.LlmManager;
import com.wy.agent.core.safety.SafetyEngine;
import com.wy.agent.core.session.SessionManager;
import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolRegistry;
import com.wy.agent.core.spi.ToolResult;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgentTest {

    @Mock
    ChatLanguageModel chatModel;
    @Mock
    LlmManager llmManager;

    SafetyEngine safety;
    SessionManager session;
    ToolRegistry registry;
    Agent agent;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        WyAgentConfig config = new WyAgentConfig();
        safety = new SafetyEngine(config.getSafety());
        session = new SessionManager(tempDir.resolve("session.json"), 100);
        registry = new ToolRegistry();
        agent = new Agent(safety, session, registry);
    }

    @Test
    void shouldInitializeWithAllComponents(@TempDir Path tempDir) {
        WyAgentConfig config = new WyAgentConfig();
        SafetyEngine s = new SafetyEngine(config.getSafety());
        SessionManager sess = new SessionManager(tempDir.resolve("session.json"), 100);
        ToolRegistry reg = new ToolRegistry();
        Agent a = new Agent(s, sess, reg);
        assertNotNull(a);
    }

    @Test
    void shouldEchoWhenNoLlm() {
        Agent.AgentResponse response = agent.process("hello");
        assertTrue(response.getMessage().contains("Received: hello"));
        assertFalse(response.isRequiresConfirmation());
    }

    @Test
    void shouldUseLlmAndReturnText() {
        when(llmManager.isAvailable()).thenReturn(true);
        when(llmManager.getModel()).thenReturn(chatModel);
        when(chatModel.generate(anyList(), anyList()))
                .thenReturn(Response.from(AiMessage.from("Hello! How can I help?")));

        agent.setLlmManager(llmManager);
        Agent.AgentResponse response = agent.process("hi");

        assertEquals("Hello! How can I help?", response.getMessage());
        assertFalse(response.isRequiresConfirmation());
    }

    @Test
    void shouldCallToolAndReturnResult() {
        AgentTool mockTool = mock(AgentTool.class);
        when(mockTool.name()).thenReturn("greeter");
        when(mockTool.description()).thenReturn("Says hello");
        when(mockTool.parameters()).thenReturn(Map.of(
                "type", "object",
                "properties", Map.of("name", Map.of("type", "string")),
                "required", List.of("name")
        ));
        when(mockTool.execute(anyMap(), any(ToolContext.class)))
                .thenReturn(ToolResult.builder().success(true).data("Hello, World!").build());
        registry.register(mockTool);

        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .id("call_1").name("greeter")
                .arguments("{\"name\": \"World\"}").build();
        when(llmManager.isAvailable()).thenReturn(true);
        when(llmManager.getModel()).thenReturn(chatModel);
        when(chatModel.generate(anyList(), anyList()))
                .thenReturn(Response.from(AiMessage.from(request)))
                .thenReturn(Response.from(AiMessage.from("Said hello to World")));

        agent.setLlmManager(llmManager);
        Agent.AgentResponse response = agent.process("say hello");

        assertTrue(response.getMessage().contains("hello"));
        verify(mockTool).execute(anyMap(), any(ToolContext.class));
    }

    @Test
    void shouldStopAfterMaxIterations() {
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .id("call_1").name("shell")
                .arguments("{\"command\": \"ls\"}").build();

        when(llmManager.isAvailable()).thenReturn(true);
        when(llmManager.getModel()).thenReturn(chatModel);
        // Always return tool calls — never a text response
        when(chatModel.generate(anyList(), anyList()))
                .thenReturn(Response.from(AiMessage.from(request)));

        agent.setLlmManager(llmManager);
        Agent.AgentResponse response = agent.process("loop");

        assertTrue(response.getMessage().contains("maximum tool iterations"));
    }

    @Test
    void shouldBlockBlockedTools() {
        AgentTool mockTool = mock(AgentTool.class);
        when(mockTool.name()).thenReturn("shell");
        when(mockTool.description()).thenReturn("Execute shell commands");
        when(mockTool.parameters()).thenReturn(Map.of(
                "type", "object",
                "properties", Map.of("command", Map.of("type", "string")),
                "required", List.of("command")
        ));
        registry.register(mockTool);

        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .id("call_1").name("shell")
                .arguments("{\"command\": \"sudo rm -rf /\"}").build();

        when(llmManager.isAvailable()).thenReturn(true);
        when(llmManager.getModel()).thenReturn(chatModel);
        when(chatModel.generate(anyList(), anyList()))
                .thenReturn(Response.from(AiMessage.from(request)))
                .thenReturn(Response.from(AiMessage.from("Blocked dangerous command")));

        agent.setLlmManager(llmManager);
        Agent.AgentResponse response = agent.process("delete everything");

        assertTrue(
                response.getMessage().contains("Blocked") || response.getMessage().contains("Requires confirmation"),
                "Expected blocking or confirmation message, got: " + response.getMessage());
        verify(mockTool, never()).execute(anyMap(), any(ToolContext.class));
    }

    @Test
    void shouldParseSimpleJsonArgs() {
        Map<String, Object> args = Agent.parseJsonArgs("{\"key\": \"value\"}");
        assertEquals("value", args.get("key"));

        args = Agent.parseJsonArgs("{\"a\": 42, \"b\": 3.14, \"c\": true}");
        assertEquals(42, args.get("a"));
        assertEquals(3.14, args.get("b"));
        assertEquals(true, args.get("c"));

        args = Agent.parseJsonArgs("{}");
        assertTrue(args.isEmpty());

        args = Agent.parseJsonArgs(null);
        assertTrue(args.isEmpty());
    }
}
