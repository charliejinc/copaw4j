package io.copaw4j.core.model;

import lombok.Data;
import java.util.List;

@Data
public class AgentConfig {
    private String id;
    private String name;
    private String description;
    private String workspaceDir;
    private String language = "zh";
    private ModelConfig model;
    private ChannelConfig channels;
    private McpConfig mcp;
    private HeartbeatConfig heartbeat;
    private ToolsConfig tools;
}
