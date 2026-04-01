package io.copaw4j.core.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Request DTO for configuring a provider.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProviderConfigRequest {

    private String api_key;
    private String base_url;
    private String chat_model;
    private Map<String, Object> generate_kwargs;
}