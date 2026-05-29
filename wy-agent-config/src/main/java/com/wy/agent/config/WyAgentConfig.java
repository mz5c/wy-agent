package com.wy.agent.config;

import java.util.Collections;
import java.util.List;

public class WyAgentConfig {
    private LlmConfig llm = new LlmConfig();
    private SafetyConfig safety = new SafetyConfig();
    private SessionConfig session = new SessionConfig();
    private ToolsConfig tools = new ToolsConfig();

    public LlmConfig getLlm() { return llm; }
    public void setLlm(LlmConfig llm) { this.llm = llm; }
    public SafetyConfig getSafety() { return safety; }
    public void setSafety(SafetyConfig safety) { this.safety = safety; }
    public SessionConfig getSession() { return session; }
    public void setSession(SessionConfig session) { this.session = session; }
    public ToolsConfig getTools() { return tools; }
    public void setTools(ToolsConfig tools) { this.tools = tools; }

    public static class LlmConfig {
        private String provider = "anthropic";
        private String model = "claude-sonnet-4-20250514";
        private String apiKey = "${ANTHROPIC_API_KEY}";
        private String baseUrl;
        private int maxTokens = 4096;
        private double temperature = 0.3;

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public int getMaxTokens() { return maxTokens; }
        public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }
        public double getTemperature() { return temperature; }
        public void setTemperature(double temperature) { this.temperature = temperature; }
    }

    public static class SafetyConfig {
        private String mode = "normal";
        private List<String> whitelist = Collections.emptyList();
        private List<String> blacklist = Collections.emptyList();

        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
        public List<String> getWhitelist() { return whitelist; }
        public void setWhitelist(List<String> whitelist) { this.whitelist = whitelist; }
        public List<String> getBlacklist() { return blacklist; }
        public void setBlacklist(List<String> blacklist) { this.blacklist = blacklist; }
    }

    public static class SessionConfig {
        private boolean autoSave = true;
        private int maxHistory = 100;
        private String persistPath = "~/.wy-agent/sessions/";

        public boolean isAutoSave() { return autoSave; }
        public void setAutoSave(boolean autoSave) { this.autoSave = autoSave; }
        public int getMaxHistory() { return maxHistory; }
        public void setMaxHistory(int maxHistory) { this.maxHistory = maxHistory; }
        public String getPersistPath() { return persistPath; }
        public void setPersistPath(String persistPath) { this.persistPath = persistPath; }
    }

    public static class ToolsConfig {
        private List<String> disabled = Collections.emptyList();

        public List<String> getDisabled() { return disabled; }
        public void setDisabled(List<String> disabled) { this.disabled = disabled; }
    }
}
