package io.copaw4j.core.service;

import io.copaw4j.core.model.ProviderConfig;
import io.copaw4j.core.model.provider.ModelInfo;
import io.copaw4j.core.model.provider.ModelSlotConfig;
import io.copaw4j.core.model.provider.ProviderInfo;
import io.copaw4j.core.service.provider.Provider;
import io.copaw4j.core.service.provider.builtin.BuiltinProviders;
import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Service for managing LLM providers and models.
 */
@Slf4j
@Service
public class ProviderManagerService {

    private final Map<String, Provider> builtinProviders = new ConcurrentHashMap<>();
    private final Map<String, Provider> customProviders = new ConcurrentHashMap<>();
    private ModelSlotConfig activeModel;

    @PostConstruct
    public void init() {
        // Initialize built-in providers
        initBuiltinProviders();
        // Load saved provider configurations
        loadProviderConfig();
        log.info("ProviderManagerService initialized with {} built-in providers and {} custom providers",
                builtinProviders.size(), customProviders.size());
    }

    /**
     * Load provider configuration from disk.
     */
    private void loadProviderConfig() {
        Path configPath = PathUtils.getConfigDir().resolve("providers.json");
        try {
            ProviderConfig savedConfig = JsonUtils.read(configPath, ProviderConfig.class);
            if (savedConfig != null) {
                log.info("Loading saved provider configuration");
                // Restore active model
                if (savedConfig.getActiveModel() != null) {
                    String providerId = savedConfig.getActiveModel().getProviderId();
                    String model = savedConfig.getActiveModel().getModel();
                    if (providerId != null && model != null && hasProvider(providerId)) {
                        activeModel = new ModelSlotConfig(providerId, model);
                        log.info("Restored active model: {}/{}", providerId, model);
                    }
                }
                // Restore provider settings (API keys, base URLs)
                if (savedConfig.getProviders() != null) {
                    for (Map.Entry<String, ProviderConfig.ProviderSettings> entry : savedConfig.getProviders().entrySet()) {
                        String providerId = entry.getKey();
                        ProviderConfig.ProviderSettings settings = entry.getValue();
                        Provider p = getProvider(providerId);
                        if (p != null && settings != null) {
                            Map<String, Object> config = new HashMap<>();
                            if (settings.getApiKey() != null && !settings.getApiKey().isEmpty()) {
                                config.put("api_key", settings.getApiKey());
                            }
                            if (settings.getBaseUrl() != null && !settings.getBaseUrl().isEmpty()) {
                                config.put("base_url", settings.getBaseUrl());
                            }
                            if (!config.isEmpty()) {
                                p.updateConfig(config);
                                log.info("Restored settings for provider: {}", providerId);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to load provider config, using defaults: {}", e.getMessage());
        }
    }

    /**
     * Save provider configuration to disk.
     */
    public void saveProviderConfig() {
        Path configPath = PathUtils.getConfigDir().resolve("providers.json");
        try {
            ProviderConfig config = new ProviderConfig();
            config.setVersion(1);
            // Save active model
            if (activeModel != null) {
                ProviderConfig.ActiveModelConfig active = new ProviderConfig.ActiveModelConfig();
                active.setProviderId(activeModel.getProviderId());
                active.setModel(activeModel.getModel());
                config.setActiveModel(active);
            }
            // Save provider settings (only non-default values)
            Map<String, ProviderConfig.ProviderSettings> providers = new HashMap<>();
            for (Map.Entry<String, Provider> entry : builtinProviders.entrySet()) {
                Provider p = entry.getValue();
                String apiKey = p.getApiKey();
                String baseUrl = p.getBaseUrl();
                // Only save if non-empty and different from built-in default
                ProviderConfig.ProviderSettings settings = new ProviderConfig.ProviderSettings();
                boolean hasSettings = false;
                if (apiKey != null && !apiKey.isEmpty()) {
                    settings.setApiKey(apiKey);
                    hasSettings = true;
                }
                if (baseUrl != null && !baseUrl.isEmpty()) {
                    settings.setBaseUrl(baseUrl);
                    hasSettings = true;
                }
                if (hasSettings) {
                    providers.put(entry.getKey(), settings);
                }
            }
            for (Map.Entry<String, Provider> entry : customProviders.entrySet()) {
                Provider p = entry.getValue();
                String apiKey = p.getApiKey();
                String baseUrl = p.getBaseUrl();
                ProviderConfig.ProviderSettings settings = new ProviderConfig.ProviderSettings();
                boolean hasSettings = false;
                if (apiKey != null && !apiKey.isEmpty()) {
                    settings.setApiKey(apiKey);
                    hasSettings = true;
                }
                if (baseUrl != null && !baseUrl.isEmpty()) {
                    settings.setBaseUrl(baseUrl);
                    hasSettings = true;
                }
                if (hasSettings) {
                    providers.put(entry.getKey(), settings);
                }
            }
            if (!providers.isEmpty()) {
                config.setProviders(providers);
            }
            JsonUtils.write(configPath, config);
            log.info("Saved provider configuration to {}", configPath);
        } catch (Exception e) {
            log.error("Failed to save provider config: {}", e.getMessage());
        }
    }

    private void initBuiltinProviders() {
        // Register all built-in providers from BuiltinProviders
        BuiltinProviders.getAll().forEach(p -> {
            builtinProviders.put(p.getId(), p);
            log.debug("Registered built-in provider: {}", p.getId());
        });

        // Set default active model to DashScope
        log.info("Checking if dashscope exists: builtinProviders={}, containsDashscope={}",
            builtinProviders.isEmpty(), builtinProviders.containsKey("dashscope"));
        if (!builtinProviders.isEmpty() && builtinProviders.containsKey("dashscope")) {
            activeModel = new ModelSlotConfig("dashscope", "qwen-plus");
            log.info("Set default activeModel to dashscope/qwen-plus");
        } else {
            log.warn("Could not set default activeModel - dashscope not found in providers");
        }
    }

    /**
     * List all providers (built-in + custom).
     */
    public List<ProviderInfo> listProviders() {
        List<ProviderInfo> result = new ArrayList<>();
        for (Provider p : builtinProviders.values()) {
            result.add(p.getInfo());
        }
        for (Provider p : customProviders.values()) {
            result.add(p.getInfo());
        }
        return result;
    }

    /**
     * Get a specific provider by ID.
     */
    public Provider getProvider(String providerId) {
        Provider p = builtinProviders.get(providerId);
        if (p == null) {
            p = customProviders.get(providerId);
        }
        return p;
    }

    /**
     * Get provider info.
     */
    public ProviderInfo getProviderInfo(String providerId) {
        Provider p = getProvider(providerId);
        return p != null ? p.getInfo() : null;
    }

    /**
     * Update provider configuration.
     */
    public boolean updateProvider(String providerId, Map<String, Object> config) {
        Provider p = getProvider(providerId);
        if (p == null) {
            return false;
        }
        p.updateConfig(config);
        saveProviderConfig();
        return true;
    }

    /**
     * Add a custom provider.
     */
    public ProviderInfo addCustomProvider(ProviderInfo info) throws IllegalArgumentException {
        if (customProviders.containsKey(info.getId())) {
            throw new IllegalArgumentException("Provider '" + info.getId() + "' already exists");
        }
        if (builtinProviders.containsKey(info.getId())) {
            throw new IllegalArgumentException("Cannot override built-in provider '" + info.getId() + "'");
        }

        Provider custom = Provider.custom(info);
        customProviders.put(info.getId(), custom);
        saveProviderConfig();
        return custom.getInfo();
    }

    /**
     * Remove a custom provider.
     */
    public boolean removeCustomProvider(String providerId) {
        if (!customProviders.containsKey(providerId)) {
            return false;
        }
        customProviders.remove(providerId);
        return true;
    }

    /**
     * Add a model to a provider.
     */
    public ProviderInfo addModelToProvider(String providerId, ModelInfo modelInfo) throws IllegalArgumentException {
        Provider p = getProvider(providerId);
        if (p == null) {
            throw new IllegalArgumentException("Provider '" + providerId + "' not found");
        }
        p.addModel(modelInfo);
        return p.getInfo();
    }

    /**
     * Remove a model from a provider.
     */
    public ProviderInfo deleteModelFromProvider(String providerId, String modelId) throws IllegalArgumentException {
        Provider p = getProvider(providerId);
        if (p == null) {
            throw new IllegalArgumentException("Provider '" + providerId + "' not found");
        }
        p.deleteModel(modelId);
        return p.getInfo();
    }

    /**
     * Get active model config.
     */
    public ModelSlotConfig getActiveModel() {
        log.info("getActiveModel called, returning: providerId={}, model={}",
            activeModel != null ? activeModel.getProviderId() : "null",
            activeModel != null ? activeModel.getModel() : "null");
        return activeModel;
    }

    /**
     * Activate a model.
     */
    public void activateModel(String providerId, String model) throws IllegalArgumentException {
        Provider p = getProvider(providerId);
        if (p == null) {
            throw new IllegalArgumentException("Provider '" + providerId + "' not found");
        }
        if (!p.hasModel(model)) {
            throw new IllegalArgumentException("Model '" + model + "' not found in provider '" + providerId + "'");
        }
        this.activeModel = new ModelSlotConfig(providerId, model);
        log.info("Activated model: provider={}, model={}", providerId, model);
        saveProviderConfig();
    }

    /**
     * Get all provider IDs.
     */
    public List<String> getProviderIds() {
        List<String> ids = new ArrayList<>(builtinProviders.keySet());
        ids.addAll(customProviders.keySet());
        return ids;
    }

    /**
     * Check if provider exists.
     */
    public boolean hasProvider(String providerId) {
        return builtinProviders.containsKey(providerId) || customProviders.containsKey(providerId);
    }

    /**
     * Get the raw API key for a provider.
     */
    public String getProviderApiKey(String providerId) {
        Provider p = getProvider(providerId);
        return p != null ? p.getApiKey() : null;
    }

    /**
     * Get the base URL for a provider.
     */
    public String getProviderBaseUrl(String providerId) {
        Provider p = getProvider(providerId);
        return p != null ? p.getBaseUrl() : null;
    }
}