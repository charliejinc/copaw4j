package io.copaw4j.core.service.provider;

import io.copaw4j.core.model.provider.ModelInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Abstract base class for all provider implementations.
 */
public abstract class AbstractProvider implements Provider {

    protected final String id;
    protected String name;
    protected String baseUrl;
    protected String apiKey;
    protected String apiKeyPrefix;
    protected String chatModel;
    protected List<ModelInfo> models;
    protected List<ModelInfo> extraModels;
    protected Map<String, Object> generateKwargs;
    protected boolean isCustom;
    protected boolean isLocal;
    protected boolean supportModelDiscovery;
    protected boolean supportConnectionCheck;
    protected boolean freezeUrl;
    protected boolean requireApiKey;

    protected AbstractProvider(String id, String name, String baseUrl, String apiKey,
                              String apiKeyPrefix, String chatModel, List<ModelInfo> models,
                              Map<String, Object> generateKwargs) {
        this.id = id;
        this.name = name;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.apiKeyPrefix = apiKeyPrefix;
        this.chatModel = chatModel != null ? chatModel : "OpenAIChatModel";
        this.models = models != null ? new ArrayList<>(models) : new ArrayList<>();
        this.extraModels = new ArrayList<>();
        this.generateKwargs = generateKwargs;
        this.isCustom = false;
        this.isLocal = false;
        this.supportModelDiscovery = false;
        this.supportConnectionCheck = true;
        this.freezeUrl = false;
        this.requireApiKey = true;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public List<ModelInfo> getAllModels() {
        List<ModelInfo> all = new ArrayList<>(models);
        all.addAll(extraModels);
        return all;
    }

    @Override
    public boolean hasModel(String modelId) {
        return getAllModels().stream().anyMatch(m -> m.getId().equals(modelId));
    }

    @Override
    public void addModel(ModelInfo modelInfo) {
        if (!hasModel(modelInfo.getId())) {
            extraModels.add(modelInfo);
        }
    }

    @Override
    public void deleteModel(String modelId) {
        extraModels.removeIf(m -> m.getId().equals(modelId));
    }

    @Override
    public void updateConfig(Map<String, Object> config) {
        if (config.containsKey("name") && config.get("name") != null) {
            this.name = String.valueOf(config.get("name"));
        }
        if (!freezeUrl && config.containsKey("base_url") && config.get("base_url") != null) {
            this.baseUrl = String.valueOf(config.get("base_url"));
        }
        if (config.containsKey("api_key") && config.get("api_key") != null) {
            this.apiKey = String.valueOf(config.get("api_key"));
        }
        if (isCustom && config.containsKey("chat_model") && config.get("chat_model") != null) {
            this.chatModel = String.valueOf(config.get("chat_model"));
        }
        if (config.containsKey("generate_kwargs") && config.get("generate_kwargs") != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> kwargs = (Map<String, Object>) config.get("generate_kwargs");
            this.generateKwargs = kwargs;
        }
    }

    /**
     * Mask the API key for security.
     */
    protected String maskApiKey() {
        if (apiKey == null || apiKey.isEmpty()) {
            return "";
        }
        if (apiKeyPrefix != null && !apiKeyPrefix.isEmpty() && apiKey.startsWith(apiKeyPrefix)) {
            return apiKeyPrefix + "******";
        }
        return "******";
    }

    /**
     * Get the raw (unmasked) API key.
     */
    public String getApiKey() {
        return apiKey;
    }

    /**
     * Get the base URL.
     */
    public String getBaseUrl() {
        return baseUrl;
    }
}