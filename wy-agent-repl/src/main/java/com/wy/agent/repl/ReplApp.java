package com.wy.agent.repl;

import com.wy.agent.config.ConfigLoader;
import com.wy.agent.config.WyAgentConfig;
import com.wy.agent.core.agent.Agent;
import com.wy.agent.core.llm.LlmManager;
import com.wy.agent.core.safety.SafetyEngine;
import com.wy.agent.core.session.SessionManager;
import com.wy.agent.core.spi.ToolRegistry;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

public class ReplApp {
    private static final Set<String> BUILTIN_COMMANDS = Set.of(
            "/help", "/exit", "/quit", "/config", "/model", "/session", "/tools", "/confirm"
    );

    private final Agent agent;
    private final LineReader reader;

    public ReplApp(Agent agent, LineReader reader) {
        this.agent = agent;
        this.reader = reader;
    }

    public static boolean isBuiltin(String input) {
        if (!input.startsWith("/")) return false;
        String cmd = input.contains(" ") ? input.substring(0, input.indexOf(" ")) : input;
        return BUILTIN_COMMANDS.contains(cmd);
    }

    public void start() {
        println("wy-agent v" + getVersion());
        println("Type '/help' for commands, 'exit' to quit.");
        println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        println("");

        while (true) {
            try {
                String input = reader.readLine("You > ");
                if (input == null) break;
                String trimmed = input.trim();
                if (trimmed.isEmpty()) continue;
                if (isBuiltin(trimmed)) {
                    handleBuiltin(trimmed);
                    continue;
                }
                var response = agent.process(trimmed);
                println("Agent > " + response.getMessage());
            } catch (UserInterruptException e) {
                println("\nUse '/exit' to quit.");
            } catch (EndOfFileException e) {
                break;
            }
        }
    }

    private void handleBuiltin(String input) {
        String cmd = input.contains(" ") ? input.substring(0, input.indexOf(" ")) : input;
        switch (cmd) {
            case "/help" -> printHelp();
            case "/exit", "/quit" -> { println("Goodbye."); System.exit(0); }
            case "/tools" -> handleTools();
            case "/confirm" -> handleConfirm(input);
            default -> println("Unknown command. Type '/help' for available commands.");
        }
    }

    private void printHelp() {
        println("""
                Available commands:
                  /help               Show this help
                  /exit, /quit        Exit wy-agent
                  /tools              List available tools
                  /confirm on|off     Toggle confirmation mode

                Any other input will be processed by the AI agent.
                """);
    }

    private void handleTools() {
        var tools = agent.getToolRegistry().getAllTools();
        if (tools.isEmpty()) {
            println("No tools registered.");
            return;
        }
        println("Registered tools:");
        for (var tool : tools) {
            println("  - " + tool.name() + ": " + tool.description());
        }
    }

    private void handleConfirm(String input) {
        if (input.contains("off")) {
            println("Confirmation mode: OFF (expert mode)");
        } else {
            println("Confirmation mode: ON (normal mode)");
        }
    }

    private void println(String msg) { System.out.println(msg); }

    private String getVersion() {
        var pkg = getClass().getPackage();
        return pkg != null && pkg.getImplementationVersion() != null
                ? pkg.getImplementationVersion() : "0.1.0-SNAPSHOT";
    }

    private static LlmManager createLlmManager(WyAgentConfig config) {
        try {
            return new LlmManager(config.getLlm());
        } catch (Exception e) {
            System.err.println("Warning: Failed to initialize LLM (" + e.getMessage()
                    + "). Running in offline mode.");
            return null;
        }
    }

    public static void main(String[] args) throws IOException {
        WyAgentConfig config = new ConfigLoader().load();
        SafetyEngine safety = new SafetyEngine(config.getSafety());
        LlmManager llmManager = createLlmManager(config);
        Path sessionPath = Path.of(config.getSession().getPersistPath()
                .replaceFirst("^~", System.getProperty("user.home")));
        SessionManager session = new SessionManager(
                sessionPath.resolve("default.json"),
                config.getSession().getMaxHistory());
        ToolRegistry registry = new ToolRegistry();
        Agent agent = new Agent(safety, session, registry);
        agent.setLlmManager(llmManager);
        Terminal terminal = TerminalBuilder.builder().system(true).build();
        LineReader reader = LineReaderBuilder.builder().terminal(terminal).build();
        new ReplApp(agent, reader).start();
    }
}
