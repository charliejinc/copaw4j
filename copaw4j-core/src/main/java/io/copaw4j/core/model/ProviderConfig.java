package io.copaw4j.core.model;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * Persistent configuration for LLM providers.
 * Stored in ~/.copaw4j/providers.json
 */
@Data
public class ProviderConfig {
    private int version = 1;
    private ActiveModelConfig activeModel;
    private Map<String, ProviderSettings> providers;

    @Data
    public static class ActiveModelConfig {
        private String providerId;
        private String model;
    }

    @Data
    public static class ProviderSettings {
        private String apiKey;
        private String baseUrl;
    }
}