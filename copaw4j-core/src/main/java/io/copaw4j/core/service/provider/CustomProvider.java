package io.copaw4j.core.service.provider;

import io.copaw4j.core.model.provider.ModelInfo;
import io.copaw4j.core.model.provider.ProviderInfo;

import java.util.ArrayList;
import java.util.Map;

/**
 * Custom provider implementation for user-created providers.
 */
public class CustomProvider extends AbstractProvider {

    public CustomProvider(ProviderInfo info) {
        super(
                info.getId(),
                info.getName(),
                info.getBaseUrl() != null ? info.getBaseUrl() : "",
                info.getApiKey() != null ? info.getApiKey() : "",
                info.getApiKeyPrefix() != null ? info.getApiKeyPrefix() : "",
                "OpenAIChatModel",  // Default for custom
                new ArrayList<>(),
                info.getGenerateKwargs()
        );
        this.isCustom = true;
        this.extraModels = new ArrayList<>();
        if (info.getExtraModels() != null) {
            this.extraModels.addAll(info.getExtraModels());
        }
        if (info.getModels() != null) {
            this.models = new ArrayList<>(info.getModels());
        }
        this.supportConnectionCheck = false;
        this.freezeUrl = false;
        this.requireApiKey = info.getRequireApiKey() != null ? info.getRequireApiKey() : true;
    }

    @Override
    public ProviderInfo getInfo() {
        return ProviderInfo.builder()
                .id(id)
                .name(name)
                .baseUrl(baseUrl)
                .apiKey(maskApiKey())
                .apiKeyPrefix(apiKeyPrefix)
                .chatModel(chatModel)
                .models(models)
                .extraModels(extraModels)
                .isCustom(true)
                .isLocal(false)
                .supportModelDiscovery(false)
                .supportConnectionCheck(false)
                .freezeUrl(false)
                .requireApiKey(requireApiKey)
                .generateKwargs(generateKwargs)
                .build();
    }
}