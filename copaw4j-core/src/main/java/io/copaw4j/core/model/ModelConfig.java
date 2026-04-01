package io.copaw4j.core.model;

import lombok.Data;

@Data
public class ModelConfig {
    private String provider;
    private String model;
    private String apiKey;
    private String baseUrl;
}
