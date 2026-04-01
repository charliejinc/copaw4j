package io.copaw4j.core.model;

import lombok.Data;

@Data
public class McpConfig {
    private boolean enabled;
    private String serverCommand;
    private String serverArgs;
}
