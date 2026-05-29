package com.wy.agent.core.llm;

import com.wy.agent.config.WyAgentConfig.LlmConfig;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.anthropic.AnthropicChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.Duration;

public class LlmManager {
    private static final Logger log = LoggerFactory.getLogger(LlmManager.class);

    private final ChatLanguageModel model;
    private final String provider;
    private final String modelName;
    private volatile boolean available;

    public LlmManager(LlmConfig config) {
        this.provider = config.getProvider();
        this.modelName = config.getModel();
        this.model = createModel(config);
        this.available = true;
        log.info("LLM manager initialized with provider={} model={}", provider, modelName);
    }

    private ChatLanguageModel createModel(LlmConfig config) {
        return switch (config.getProvider().toLowerCase()) {
            case "anthropic" -> AnthropicChatModel.builder()
                    .apiKey(config.getApiKey())
                    .modelName(config.getModel())
                    .maxTokens(config.getMaxTokens())
                    .temperature(config.getTemperature())
                    .timeout(Duration.ofSeconds(60))
                    .build();
            case "openai" -> {
                var builder = OpenAiChatModel.builder()
                        .apiKey(config.getApiKey())
                        .modelName(config.getModel())
                        .maxTokens(config.getMaxTokens())
                        .temperature(config.getTemperature())
                        .timeout(Duration.ofSeconds(60));
                if (config.getBaseUrl() != null && !config.getBaseUrl().isBlank()) {
                    builder.baseUrl(config.getBaseUrl());
                }
                yield builder.build();
            }
            default -> throw new IllegalArgumentException(
                    "Unsupported LLM provider: " + config.getProvider()
                    + ". Supported: anthropic, openai");
        };
    }

    public ChatLanguageModel getModel() {
        return model;
    }

    public String getProvider() {
        return provider;
    }

    public String getModelName() {
        return modelName;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
