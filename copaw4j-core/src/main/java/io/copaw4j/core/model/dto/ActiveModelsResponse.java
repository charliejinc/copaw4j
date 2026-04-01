package io.copaw4j.core.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * API response DTO for active models info.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActiveModelsResponse {

    private ModelSlotResponse active_llm;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModelSlotResponse {
        private String provider_id;
        private String model;
    }
}