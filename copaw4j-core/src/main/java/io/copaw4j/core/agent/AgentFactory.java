package io.copaw4j.core.agent;

import io.agentscope.core.ReActAgent;
import io.agentscope.core.memory.InMemoryMemory;
import io.agentscope.core.memory.Memory;
import io.agentscope.core.model.Model;
import io.agentscope.core.tool.Toolkit;
import io.copaw4j.core.service.ModelProviderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Factory for creating AgentScope agents with LLM integration.
 * Creates ReActAgent instances with proper model, memory, and toolkit configuration.
 */
@Slf4j
@Component
public class AgentFactory {

    private final ModelProviderService modelProviderService;
    private final Map<String, ReActAgent> agentCache = new ConcurrentHashMap<>();

    public AgentFactory(ModelProviderService modelProviderService) {
        this.modelProviderService = modelProviderService;
    }

    /**
     * Create or get a ReActAgent for the given configuration.
     *
     * @param config Agent configuration
     * @return ReActAgent instance
     */
    public ReActAgent createAgent(CoPaw4JAgentConfig config) {
        String agentId = config.getAgentId();
        return agentCache.computeIfAbsent(agentId, id -> buildAgent(config));
    }

    /**
     * Check if agent exists.
     */
    public boolean hasAgent(String agentId) {
        return agentCache.containsKey(agentId);
    }

    /**
     * Get existing agent or null.
     */
    public ReActAgent getAgent(String agentId) {
        return agentCache.get(agentId);
    }

    /**
     * Remove agent from cache.
     */
    public void removeAgent(String agentId) {
        agentCache.remove(agentId);
        log.info("Removed agent: {}", agentId);
    }

    /**
     * Clear all agents.
     */
    public void clearAll() {
        agentCache.clear();
        log.info("Cleared all agents");
    }

    /**
     * Build a ReActAgent from configuration.
     */
    private ReActAgent buildAgent(CoPaw4JAgentConfig config) {
        log.info("Building ReActAgent: {}", config.getAgentId());

        // Create model from configuration
        Model model = modelProviderService.createModel(
                config.getModelProvider(),
                config.getModelName(),
                config.getApiKey(),
                config.getBaseUrl()
        );

        // Create memory
        Memory memory = createMemory(config);

        // Create toolkit
        Toolkit toolkit = createToolkit(config);

        // Build ReActAgent
        ReActAgent.Builder builder = ReActAgent.builder()
                .name(config.getName())
                .description(config.getDescription())
                .model(model)
                .memory(memory)
                .toolkit(toolkit)
                .maxIters(config.getMaxIterations());

        // Set system prompt
        if (config.getSystemPrompt() != null) {
            builder.sysPrompt(config.getSystemPrompt());
        }

        return builder.build();
    }

    /**
     * Create memory based on configuration.
     */
    private Memory createMemory(CoPaw4JAgentConfig config) {
        // Default to InMemoryMemory, can be extended for file-based memory
        return new InMemoryMemory();
    }

    /**
     * Create toolkit based on configuration.
     */
    private Toolkit createToolkit(CoPaw4JAgentConfig config) {
        Toolkit toolkit = new Toolkit();

        // Register tools from configuration
        if (config.getTools() != null) {
            for (Object tool : config.getTools()) {
                toolkit.registerTool(tool);
            }
        }

        return toolkit;
    }

    /**
     * Get all cached agent IDs.
     */
    public List<String> getAgentIds() {
        return new ArrayList<>(agentCache.keySet());
    }
}