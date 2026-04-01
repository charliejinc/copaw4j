package io.copaw4j.core.model.provider;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Model information from a provider.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelInfo {
    private String id;
    private String name;
    private Boolean supportsMultimodal;
    private Boolean supportsImage;
    private Boolean supportsVideo;
    private String probeSource;  // "documentation" or "probed"
}