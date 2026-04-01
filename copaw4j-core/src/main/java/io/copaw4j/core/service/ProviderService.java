package io.copaw4j.core.service;

import io.copaw4j.core.model.dto.ActiveModelsResponse;
import io.copaw4j.core.model.dto.ProviderApiMapper;
import io.copaw4j.core.model.dto.ProviderConfigRequest;
import io.copaw4j.core.model.dto.ProviderResponse;
import io.copaw4j.core.model.provider.ModelInfo;
import io.copaw4j.core.service.provider.Provider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Business logic service for provider and model management.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProviderService {

    private final ProviderManagerService providerManager;

    /**
     * List all providers (built-in + custom).
     */
    public List<ProviderResponse> listProviders() {
        return providerManager.listProviders().stream()
                .map(ProviderApiMapper::toResponse)
                .toList();
    }

    /**
     * Get a specific provider by ID.
     */
    public ProviderResponse getProvider(String providerId) {
        Provider p = providerManager.getProvider(providerId);
        return p != null ? ProviderApiMapper.toResponse(p) : null;
    }

    /**
     * Configure (update) a provider.
     */
    public ProviderResponse configureProvider(String providerId, ProviderConfigRequest request) {
        Provider p = providerManager.getProvider(providerId);
        if (p == null) {
            return null;
        }

        Map<String, Object> config = new HashMap<>();
        if (request.getApi_key() != null) {
            config.put("api_key", request.getApi_key());
        }
        if (request.getBase_url() != null) {
            config.put("base_url", request.getBase_url());
        }
        if (request.getChat_model() != null) {
            config.put("chat_model", request.getChat_model());
        }
        if (request.getGenerate_kwargs() != null) {
            config.put("generate_kwargs", request.getGenerate_kwargs());
        }

        providerManager.updateProvider(providerId, config);
        return ProviderApiMapper.toResponse(providerManager.getProvider(providerId));
    }

    /**
     * Get active models.
     */
    public ActiveModelsResponse getActiveModels() {
        try {
            log.info("getActiveModels called");
            var slot = providerManager.getActiveModel();
            log.info("Got slot: {}", slot);
            if (slot == null || slot.getProviderId() == null || slot.getModel() == null) {
                log.info("Slot is null or empty, returning empty response");
                return ActiveModelsResponse.builder().build();
            }
            log.info("Converting slot to response");
            var response = ActiveModelsResponse.builder()
                    .active_llm(ProviderApiMapper.toSlotResponse(slot))
                    .build();
            log.info("Response built: {}", response);
            return response;
        } catch (Exception e) {
            log.error("Error in getActiveModels", e);
            return ActiveModelsResponse.builder().build();
        }
    }

    /**
     * Set active model.
     */
    public boolean setActiveModel(String providerId, String model) {
        try {
            providerManager.activateModel(providerId, model);
            return true;
        } catch (IllegalArgumentException e) {
            log.warn("Failed to activate model: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Add a custom provider.
     */
    public ProviderResponse addCustomProvider(String id, String name, String defaultBaseUrl,
                                               String apiKeyPrefix, String chatModel,
                                               List<ModelInfo> models) {
        var info = io.copaw4j.core.model.provider.ProviderInfo.builder()
                .id(id)
                .name(name)
                .baseUrl(defaultBaseUrl != null ? defaultBaseUrl : "")
                .apiKeyPrefix(apiKeyPrefix != null ? apiKeyPrefix : "")
                .chatModel(chatModel != null ? chatModel : "OpenAIChatModel")
                .models(models != null ? models : List.of())
                .extraModels(List.of())
                .isCustom(true)
                .isLocal(false)
                .supportModelDiscovery(false)
                .supportConnectionCheck(false)
                .freezeUrl(false)
                .requireApiKey(true)
                .generateKwargs(null)
                .build();

        var result = providerManager.addCustomProvider(info);
        return ProviderApiMapper.toResponse(result);
    }

    /**
     * Delete a custom provider.
     */
    public boolean deleteCustomProvider(String providerId) {
        return providerManager.removeCustomProvider(providerId);
    }

    /**
     * Add a model to a provider.
     */
    public ProviderResponse addModel(String providerId, String modelId, String modelName) {
        try {
            var model = ModelInfo.builder()
                    .id(modelId)
                    .name(modelName)
                    .supportsMultimodal(null)
                    .supportsImage(null)
                    .supportsVideo(null)
                    .probeSource("user_added")
                    .build();
            var result = providerManager.addModelToProvider(providerId, model);
            return ProviderApiMapper.toResponse(result);
        } catch (IllegalArgumentException e) {
            log.warn("Failed to add model: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Remove a model from a provider.
     */
    public ProviderResponse removeModel(String providerId, String modelId) {
        try {
            var result = providerManager.deleteModelFromProvider(providerId, modelId);
            return ProviderApiMapper.toResponse(result);
        } catch (IllegalArgumentException e) {
            log.warn("Failed to remove model: {}", e.getMessage());
            return null;
        }
    }
}