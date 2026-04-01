package io.copaw4j.core.agent;

import io.agentscope.core.model.GenerateOptions;
import lombok.Data;

import java.util.List;

/**
 * Configuration for CoPaw4J Agent integrated with AgentScope-Java.
 */
@Data
public class CoPaw4JAgentConfig {
    private String agentId;
    private String name;
    private String description;
    private String modelProvider;  // openai, anthropic, dashscope, etc.
    private String modelName;
    private String apiKey;
    private String baseUrl;
    private String systemPrompt;
    private String workspaceDir;

    // ReActAgent configuration
    private int maxIterations = 10;
    private GenerateOptions generateOptions;
    private List<Object> tools;  // Tool instances to register
}
