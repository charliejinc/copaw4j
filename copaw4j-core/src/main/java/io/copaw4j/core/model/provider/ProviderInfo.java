package io.copaw4j.core.model.provider;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Provider information with configuration and model list.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProviderInfo {
    private String id;
    private String name;
    private String baseUrl;
    private String apiKey;      // Masked in response
    private String apiKeyPrefix;
    private String chatModel;   // ChatModel class name (OpenAIChatModel, AnthropicChatModel, etc.)
    private List<ModelInfo> models;        // Pre-defined models
    private List<ModelInfo> extraModels;   // User-added models
    private Boolean isCustom;
    private Boolean isLocal;
    private Boolean supportModelDiscovery;
    private Boolean supportConnectionCheck;
    private Boolean freezeUrl;  // Whether base_url is editable
    private Boolean requireApiKey;
    private Map<String, Object> generateKwargs;  // Generation parameters
}