package com.wy.agent.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class ConfigLoader {
    private static final Logger log = LoggerFactory.getLogger(ConfigLoader.class);
    private static final Path PROJECT_CONFIG = Paths.get(".wy-agent.yml");
    private static final Path GLOBAL_CONFIG = Paths.get(System.getProperty("user.home"), ".wy-agent", "config.yml");
    private final Yaml yaml;

    public ConfigLoader() {
        this.yaml = new Yaml(new Constructor(WyAgentConfig.class, new LoaderOptions()));
    }

    public WyAgentConfig load() {
        WyAgentConfig config = new WyAgentConfig();
        if (Files.exists(GLOBAL_CONFIG)) {
            try (InputStream in = new FileInputStream(GLOBAL_CONFIG.toFile())) {
                WyAgentConfig global = yaml.load(in);
                merge(config, global);
                log.debug("Loaded global config from {}", GLOBAL_CONFIG);
            } catch (Exception e) {
                log.warn("Failed to load global config: {}", e.getMessage());
            }
        }
        if (Files.exists(PROJECT_CONFIG)) {
            try (InputStream in = new FileInputStream(PROJECT_CONFIG.toFile())) {
                WyAgentConfig project = yaml.load(in);
                merge(config, project);
                log.debug("Loaded project config from {}", PROJECT_CONFIG.toAbsolutePath());
            } catch (Exception e) {
                log.warn("Failed to load project config: {}", e.getMessage());
            }
        }
        resolveEnvVars(config);
        return config;
    }

    private void merge(WyAgentConfig target, WyAgentConfig source) {
        if (source.getLlm() != null) {
            WyAgentConfig.LlmConfig sl = source.getLlm();
            WyAgentConfig.LlmConfig tl = target.getLlm();
            if (sl.getProvider() != null) tl.setProvider(sl.getProvider());
            if (sl.getModel() != null) tl.setModel(sl.getModel());
            if (sl.getApiKey() != null) tl.setApiKey(sl.getApiKey());
            if (sl.getBaseUrl() != null) tl.setBaseUrl(sl.getBaseUrl());
            if (sl.getMaxTokens() != 0) tl.setMaxTokens(sl.getMaxTokens());
            if (sl.getTemperature() != 0) tl.setTemperature(sl.getTemperature());
        }
        if (source.getSafety() != null) {
            WyAgentConfig.SafetyConfig ss = source.getSafety();
            WyAgentConfig.SafetyConfig ts = target.getSafety();
            if (ss.getMode() != null) ts.setMode(ss.getMode());
            if (!ss.getWhitelist().isEmpty()) ts.setWhitelist(ss.getWhitelist());
            if (!ss.getBlacklist().isEmpty()) ts.setBlacklist(ss.getBlacklist());
        }
        if (source.getSession() != null) {
            WyAgentConfig.SessionConfig ssc = source.getSession();
            WyAgentConfig.SessionConfig tsc = target.getSession();
            if (ssc.isAutoSave() != tsc.isAutoSave()) tsc.setAutoSave(ssc.isAutoSave());
            if (ssc.getMaxHistory() != 0) tsc.setMaxHistory(ssc.getMaxHistory());
            if (ssc.getPersistPath() != null) tsc.setPersistPath(ssc.getPersistPath());
        }
        if (source.getTools() != null && !source.getTools().getDisabled().isEmpty()) {
            target.getTools().setDisabled(source.getTools().getDisabled());
        }
    }

    private void resolveEnvVars(WyAgentConfig config) {
        config.getLlm().setProvider(resolve(config.getLlm().getProvider()));
        config.getLlm().setModel(resolve(config.getLlm().getModel()));
        config.getLlm().setApiKey(resolve(config.getLlm().getApiKey()));
        config.getLlm().setBaseUrl(resolve(config.getLlm().getBaseUrl()));
        config.getSession().setPersistPath(resolve(config.getSession().getPersistPath()));
    }

    private static String resolve(String value) {
        if (value != null && value.startsWith("${") && value.endsWith("}")) {
            String envVar = value.substring(2, value.length() - 1);
            String resolved = System.getenv(envVar);
            return resolved != null ? resolved : value;
        }
        return value;
    }
}
