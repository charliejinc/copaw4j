package io.copaw4j.core.agent;

import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.Event;
import io.agentscope.core.message.Msg;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry for managing multiple agent instances.
 */
@Slf4j
@Component
public class AgentRegistry {

    private final Map<String, ReActAgent> agents = new ConcurrentHashMap<>();
    private final AgentFactory agentFactory;

    public AgentRegistry(AgentFactory agentFactory) {
        this.agentFactory = agentFactory;
    }

    /**
     * Create and register a new agent.
     */
    public void createAgent(CoPaw4JAgentConfig config) {
        log.info("Creating agent: {} ({})", config.getName(), config.getAgentId());
        ReActAgent agent = agentFactory.createAgent(config);
        agents.put(config.getAgentId(), agent);
    }

    /**
     * Get an agent by ID.
     */
    public ReActAgent getAgent(String agentId) {
        return agents.get(agentId);
    }

    /**
     * Check if an agent exists.
     */
    public boolean hasAgent(String agentId) {
        return agents.containsKey(agentId);
    }

    /**
     * Remove an agent.
     */
    public void removeAgent(String agentId) {
        agents.remove(agentId);
        agentFactory.removeAgent(agentId);
        log.info("Removed agent: {}", agentId);
    }

    /**
     * Get all registered agent IDs.
     */
    public List<String> getAgentIds() {
        return new ArrayList<>(agents.keySet());
    }

    /**
     * Check if there are any active agents.
     */
    public boolean hasAgents() {
        return !agents.isEmpty();
    }
}
