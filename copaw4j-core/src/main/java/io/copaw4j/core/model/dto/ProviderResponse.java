package io.copaw4j.core.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * API response DTO for provider info.
 * Uses snake_case field names to match frontend expectations.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProviderResponse {

    private String id;
    private String name;
    private String base_url;
    private String api_key;
    private String api_key_prefix;
    private String chat_model;
    private List<ModelResponse> models;
    private List<ModelResponse> extra_models;
    private Boolean is_custom;
    private Boolean is_local;
    private Boolean support_model_discovery;
    private Boolean support_connection_check;
    private Boolean freeze_url;
    private Boolean require_api_key;
    private Map<String, Object> generate_kwargs;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModelResponse {
        private String id;
        private String name;
        private Boolean supports_multimodal;
        private Boolean supports_image;
        private Boolean supports_video;
    }
}