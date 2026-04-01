package io.copaw4j.core.model;

import lombok.Data;

@Data
public class DingTalkConfig {
    private String appKey;
    private String appSecret;
    private String agentId;
    private boolean enabled;
}
