package io.copaw4j.core.model;

import lombok.Data;

@Data
public class FeishuConfig {
    private String appId;
    private String appSecret;
    private boolean enabled;
}
