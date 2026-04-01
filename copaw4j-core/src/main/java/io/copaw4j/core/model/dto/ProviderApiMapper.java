package io.copaw4j.core.model.dto;

import io.copaw4j.core.model.provider.ModelInfo;
import io.copaw4j.core.model.provider.ProviderInfo;
import io.copaw4j.core.service.provider.Provider;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Mapper for converting between domain models and API DTOs.
 */
public class ProviderApiMapper {

    public static ProviderResponse toResponse(Provider provider) {
        return ProviderResponse.builder()
                .id(provider.getId())
                .name(provider.getInfo().getName())
                .base_url(provider.getInfo().getBaseUrl())
                .api_key(provider.getInfo().getApiKey())
                .api_key_prefix(provider.getInfo().getApiKeyPrefix())
                .chat_model(provider.getInfo().getChatModel())
                .models(toModelResponses(provider.getInfo().getModels()))
                .extra_models(toModelResponses(provider.getInfo().getExtraModels()))
                .is_custom(provider.getInfo().getIsCustom())
                .is_local(provider.getInfo().getIsLocal())
                .support_model_discovery(provider.getInfo().getSupportModelDiscovery())
                .support_connection_check(provider.getInfo().getSupportConnectionCheck())
                .freeze_url(provider.getInfo().getFreezeUrl())
                .require_api_key(provider.getInfo().getRequireApiKey())
                .generate_kwargs(provider.getInfo().getGenerateKwargs())
                .build();
    }

    public static ProviderResponse toResponse(ProviderInfo info) {
        return ProviderResponse.builder()
                .id(info.getId())
                .name(info.getName())
                .base_url(info.getBaseUrl())
                .api_key(info.getApiKey())
                .api_key_prefix(info.getApiKeyPrefix())
                .chat_model(info.getChatModel())
                .models(toModelResponses(info.getModels()))
                .extra_models(toModelResponses(info.getExtraModels()))
                .is_custom(info.getIsCustom())
                .is_local(info.getIsLocal())
                .support_model_discovery(info.getSupportModelDiscovery())
                .support_connection_check(info.getSupportConnectionCheck())
                .freeze_url(info.getFreezeUrl())
                .require_api_key(info.getRequireApiKey())
                .generate_kwargs(info.getGenerateKwargs())
                .build();
    }

    public static List<ProviderResponse> toResponseList(List<Provider> providers) {
        return providers.stream().map(ProviderApiMapper::toResponse).collect(Collectors.toList());
    }

    private static List<ProviderResponse.ModelResponse> toModelResponses(List<ModelInfo> models) {
        if (models == null) return List.of();
        return models.stream()
                .map(ProviderApiMapper::toModelResponse)
                .collect(Collectors.toList());
    }

    public static ProviderResponse.ModelResponse toModelResponse(ModelInfo model) {
        return ProviderResponse.ModelResponse.builder()
                .id(model.getId())
                .name(model.getName())
                .supports_multimodal(model.getSupportsMultimodal())
                .supports_image(model.getSupportsImage())
                .supports_video(model.getSupportsVideo())
                .build();
    }

    public static ActiveModelsResponse.ModelSlotResponse toSlotResponse(
            io.copaw4j.core.model.provider.ModelSlotConfig config) {
        return ActiveModelsResponse.ModelSlotResponse.builder()
                .provider_id(config.getProviderId())
                .model(config.getModel())
                .build();
    }

    public static ModelInfo toModelInfo(ProviderResponse.ModelResponse model) {
        return ModelInfo.builder()
                .id(model.getId())
                .name(model.getName())
                .supportsMultimodal(model.getSupports_multimodal())
                .supportsImage(model.getSupports_image())
                .supportsVideo(model.getSupports_video())
                .probeSource("user_added")
                .build();
    }
}