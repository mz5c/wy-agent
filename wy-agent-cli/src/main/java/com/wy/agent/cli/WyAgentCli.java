package com.wy.agent.cli;

import com.wy.agent.config.ConfigLoader;
import com.wy.agent.core.agent.Agent;
import com.wy.agent.core.llm.LlmManager;
import com.wy.agent.core.safety.SafetyEngine;
import com.wy.agent.core.session.SessionManager;
import com.wy.agent.core.spi.ToolRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;

@Command(name = "wy-agent", mixinStandardHelpOptions = true,
         description = "wy-agent CLI - single command mode")
public class WyAgentCli implements Callable<Integer> {

    private static final Logger log = LoggerFactory.getLogger(WyAgentCli.class);

    @Option(names = {"-m", "--model"}, description = "LLM model to use")
    String model;

    @Option(names = {"-y", "--yes"}, description = "Skip safety confirmations")
    boolean yes;

    @Parameters(description = "Query to process")
    String query;

    @Override
    public Integer call() {
        try {
            // Load configuration
            ConfigLoader configLoader = new ConfigLoader();
            var config = configLoader.load();

            // Apply CLI overrides
            if (model != null) {
                config.getLlm().setModel(model);
            }
            if (yes) {
                config.getSafety().setMode("expert");
            }

            // Determine input: from args or stdin pipe
            String input = query;
            if (input == null || input.isBlank()) {
                try {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(System.in, StandardCharsets.UTF_8));
                    input = reader.lines().collect(Collectors.joining("\n")).trim();
                } catch (Exception e) {
                    log.error("Failed to read from stdin: {}", e.getMessage());
                }
            }

            if (input == null || input.isBlank()) {
                System.err.println("Error: No query provided. Usage: wy-agent [options] <query>");
                System.err.println("       Or pipe input: echo \"query\" | wy-agent");
                CommandLine.usage(this, System.err);
                return 1;
            }

            // Build core components
            SafetyEngine safetyEngine = new SafetyEngine(config.getSafety());
            LlmManager llmManager = createLlmManager(config);
            Path persistPath = Path.of(config.getSession().getPersistPath()
                    .replaceFirst("^~", System.getProperty("user.home")));
            SessionManager sessionManager = new SessionManager(persistPath, config.getSession().getMaxHistory());
            ToolRegistry toolRegistry = new ToolRegistry();
            Agent agent = new Agent(safetyEngine, sessionManager, toolRegistry);
            if (llmManager != null) {
                agent.setLlmManager(llmManager);
            }

            // Process
            Agent.AgentResponse response = agent.process(input);
            System.out.println(response.getMessage());
            return 0;

        } catch (Exception e) {
            log.error("Error processing command: {}", e.getMessage(), e);
            System.err.println("Error: " + e.getMessage());
            return 1;
        }
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new WyAgentCli()).execute(args);
        System.exit(exitCode);
    }

    private static LlmManager createLlmManager(com.wy.agent.config.WyAgentConfig config) {
        try {
            return new LlmManager(config.getLlm());
        } catch (Exception e) {
            System.err.println("Warning: Failed to initialize LLM (" + e.getMessage()
                    + "). Running in offline mode.");
            return null;
        }
    }
}
