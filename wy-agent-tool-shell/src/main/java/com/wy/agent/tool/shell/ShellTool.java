package com.wy.agent.tool.shell;

import com.wy.agent.core.spi.AgentTool;
import com.wy.agent.core.spi.ToolContext;
import com.wy.agent.core.spi.ToolResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Agent tool for executing shell commands.
 */
public class ShellTool implements AgentTool {
    private static final Logger log = LoggerFactory.getLogger(ShellTool.class);
    private final CommandExecutor executor;

    public ShellTool() { this.executor = new CommandExecutor(); }

    @Override
    public String name() { return "shell"; }

    @Override
    public String description() {
        return "Execute a shell command in the local system. Use this for running CLI tools, "
                + "scripts, git operations, package managers, and any command-line operations. "
                + "Returns stdout, stderr, and exit code.";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("description", "Shell command to execute");
        Map<String, Object> props = new LinkedHashMap<>();
        Map<String, Object> cmdProp = new LinkedHashMap<>();
        cmdProp.put("type", "string");
        cmdProp.put("description", "The shell command to execute");
        props.put("command", cmdProp);
        schema.put("properties", props);
        schema.put("required", java.util.List.of("command"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args, ToolContext context) {
        String command = (String) args.get("command");
        if (command == null || command.isBlank()) {
            return ToolResult.builder().success(false).error("Command cannot be empty").exitCode(-1).build();
        }
        log.debug("Executing shell command: {}", command);
        ShellResult result = executor.execute(command, context.getWorkingDir());
        if (context.getOutputCallback() != null) {
            context.getOutputCallback().accept(result.getStdout());
        }
        return ToolResult.builder()
                .success(result.isSuccess())
                .data(result.getStdout())
                .error(result.getStderr())
                .exitCode(result.getExitCode())
                .build();
    }
}
