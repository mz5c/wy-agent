package com.wy.agent.core.spi;

import java.util.Map;

public interface AgentTool {
    String name();
    String description();
    Map<String, Object> parameters();
    ToolResult execute(Map<String, Object> args, ToolContext context);
}
