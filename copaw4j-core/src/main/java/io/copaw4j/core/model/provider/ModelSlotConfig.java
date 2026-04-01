package io.copaw4j.core.model.provider;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Configuration for active model slot.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelSlotConfig {
    private String providerId;
    private String model;
}

/**
 * Active models info response.
 */
@lombok.Data
@lombok.Builder
@lombok.NoArgsConstructor
@lombok.AllArgsConstructor
class ActiveModelsInfo {
    private ModelSlotConfig activeLlm;
}