package com.wy.agent.core.safety;

import com.wy.agent.config.WyAgentConfig.SafetyConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Set;

public class SafetyEngine {
    private static final Logger log = LoggerFactory.getLogger(SafetyEngine.class);
    private static final Set<String> DANGEROUS_KEYWORDS = Set.of(
            "sudo", "su ", "chmod 777", "dd if=", "mkfs", "format",
            ":(){ :|:& };:", "> /dev/sda", "| sh", "eval ", "`rm"
    );
    private static final List<String> DEFAULT_WHITELIST_PREFIXES = List.of(
            "ls", "pwd", "echo", "cat ", "head ", "tail ", "grep ", "find ",
            "git status", "git log", "git diff", "git branch",
            "curl -s", "lsof", "ps ", "df ", "du ", "who", "date",
            "wc ", "sort ", "uniq ", "env", "which"
    );

    private final String mode;
    private final List<String> whitelist;
    private final List<String> blacklist;

    public SafetyEngine(SafetyConfig config) {
        this.mode = config.getMode() != null ? config.getMode() : "normal";
        this.whitelist = config.getWhitelist();
        this.blacklist = config.getBlacklist();
    }

    public SafetyDecision evaluate(String command) {
        if (command == null || command.isBlank()) {
            return new SafetyDecision(RiskLevel.LOW, true, false, "Empty command");
        }
        String trimmed = command.trim().toLowerCase();

        for (String pattern : blacklist) {
            if (trimmed.contains(pattern.toLowerCase())) {
                log.warn("Blacklisted command blocked: {}", command);
                return new SafetyDecision(RiskLevel.HIGH, false, false,
                        "Command matches blacklist pattern: " + pattern);
            }
        }
        for (String keyword : DANGEROUS_KEYWORDS) {
            if (trimmed.contains(keyword)) {
                if ("conservative".equals(mode)) {
                    return new SafetyDecision(RiskLevel.HIGH, false, false,
                            "Potentially dangerous command blocked in conservative mode");
                }
                return new SafetyDecision(RiskLevel.MEDIUM, true, true,
                        "Command contains dangerous pattern: " + keyword);
            }
        }
        for (String pattern : whitelist) {
            if (trimmed.startsWith(pattern.toLowerCase())) {
                return new SafetyDecision(RiskLevel.LOW, true, false, "Whitelisted command");
            }
        }
        for (String pattern : DEFAULT_WHITELIST_PREFIXES) {
            if (trimmed.startsWith(pattern)) {
                return new SafetyDecision(RiskLevel.LOW, true, false, "Whitelisted command");
            }
        }
        if ("expert".equals(mode)) {
            return new SafetyDecision(RiskLevel.LOW, true, false, "Expert mode");
        }
        return new SafetyDecision(RiskLevel.MEDIUM, true, true,
                "Command not recognized, confirmation required");
    }
}
