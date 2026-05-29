package com.wy.agent.core.spi;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ServiceLoader;

public class ToolRegistry {
    private static final Logger log = LoggerFactory.getLogger(ToolRegistry.class);
    private final List<AgentTool> tools;

    public ToolRegistry() {
        this.tools = new ArrayList<>();
        ServiceLoader.load(AgentTool.class).forEach(tool -> {
            log.debug("Registered tool: {}", tool.name());
            this.tools.add(tool);
        });
    }

    public List<AgentTool> getAllTools() { return List.copyOf(tools); }

    /** Register a tool (useful for testing or programmatic registration). */
    public void register(AgentTool tool) {
        tools.add(tool);
    }

    public Optional<AgentTool> getTool(String name) {
        return tools.stream().filter(t -> t.name().equals(name)).findFirst();
    }
}
