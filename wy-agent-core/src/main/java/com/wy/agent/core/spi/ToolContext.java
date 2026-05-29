package com.wy.agent.core.spi;

import java.nio.file.Path;
import java.util.Map;
import java.util.function.Consumer;

public class ToolContext {
    private final String sessionId;
    private final Path workingDir;
    private final Map<String, String> environment;
    private final Consumer<String> outputCallback;

    public ToolContext(String sessionId, Path workingDir,
                       Map<String, String> environment,
                       Consumer<String> outputCallback) {
        this.sessionId = sessionId;
        this.workingDir = workingDir;
        this.environment = environment;
        this.outputCallback = outputCallback;
    }

    public String getSessionId() { return sessionId; }
    public Path getWorkingDir() { return workingDir; }
    public Map<String, String> getEnvironment() { return Map.copyOf(environment); }
    public Consumer<String> getOutputCallback() { return outputCallback; }
}
