package io.copaw4j.core.service.provider;

import io.copaw4j.core.model.provider.ModelInfo;
import io.copaw4j.core.model.provider.ProviderInfo;

import java.util.List;
import java.util.Map;

/**
 * Interface for LLM provider implementations.
 */
public interface Provider {

    /**
     * Get provider ID.
     */
    String getId();

    /**
     * Get provider info for API response.
     */
    ProviderInfo getInfo();

    /**
     * Update provider configuration.
     */
    void updateConfig(Map<String, Object> config);

    /**
     * Check if provider has a specific model.
     */
    boolean hasModel(String modelId);

    /**
     * Add a model to the provider.
     */
    void addModel(ModelInfo modelInfo);

    /**
     * Delete a model from the provider.
     */
    void deleteModel(String modelId);

    /**
     * Get all models (built-in + extra).
     */
    List<ModelInfo> getAllModels();

    /**
     * Get the raw (unmasked) API key.
     */
    String getApiKey();

    /**
     * Get the base URL.
     */
    String getBaseUrl();

    /**
     * Create a custom provider.
     */
    static Provider custom(ProviderInfo info) {
        return new CustomProvider(info);
    }
}