package io.copaw4j.core.model;

import lombok.Data;
import java.util.Map;

@Data
public class Config {
    private int version = 1;
    private AgentsConfig agents;
    private SecurityConfig security;
    private String userTimezone = "Asia/Shanghai";

    @Data
    public static class AgentsConfig {
        private String language = "zh";
        private String audioMode = "auto";
        private String transcriptionProviderType = "disabled";
        private Map<String, AgentProfileRef> profiles;
    }

    @Data
    public static class AgentProfileRef {
        private String id;
        private String workspaceDir;
        private boolean enabled = true;
    }
}
