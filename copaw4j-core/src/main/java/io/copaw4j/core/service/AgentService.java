package io.copaw4j.core.service;

import io.copaw4j.core.model.Config;
import io.copaw4j.core.model.AgentConfig;
import io.copaw4j.core.util.IdGenerator;
import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@Slf4j
@Service
public class AgentService {

    private final ConfigService configService;

    public AgentService(ConfigService configService) {
        this.configService = configService;
    }

    public List<AgentSummary> listAgents() {
        Config config = configService.getConfig();
        List<AgentSummary> agents = new ArrayList<>();

        if (config.getAgents() == null || config.getAgents().getProfiles() == null) {
            return agents;
        }

        for (Map.Entry<String, Config.AgentProfileRef> entry : config.getAgents().getProfiles().entrySet()) {
            String agentId = entry.getKey();
            Config.AgentProfileRef ref = entry.getValue();
            try {
                AgentConfig agentConfig = loadAgentConfig(agentId);
                agents.add(new AgentSummary(
                    agentId,
                    agentConfig.getName(),
                    agentConfig.getDescription(),
                    ref.getWorkspaceDir(),
                    ref.isEnabled()
                ));
            } catch (Exception e) {
                agents.add(new AgentSummary(agentId, agentId, "", ref.getWorkspaceDir(), ref.isEnabled()));
            }
        }
        return agents;
    }

    public AgentConfig loadAgentConfig(String agentId) throws IOException {
        Path path = PathUtils.getAgentWorkspace(agentId).resolve("agent.json");
        return JsonUtils.read(path, AgentConfig.class);
    }

    public AgentConfig createAgent(String name, String description, String language) throws IOException {
        String agentId = generateUniqueId();
        Path workspaceDir = PathUtils.getAgentWorkspace(agentId);

        Files.createDirectories(workspaceDir);
        Files.createDirectories(workspaceDir.resolve("sessions"));
        Files.createDirectories(workspaceDir.resolve("memory"));
        Files.createDirectories(workspaceDir.resolve("skills"));

        AgentConfig config = new AgentConfig();
        config.setId(agentId);
        config.setName(name);
        config.setDescription(description);
        config.setLanguage(language);
        config.setWorkspaceDir(workspaceDir.toString());

        saveAgentConfig(agentId, config);
        addAgentRef(agentId, workspaceDir.toString());

        initializeWorkspaceFiles(workspaceDir, language);

        return config;
    }

    public void saveAgentConfig(String agentId, AgentConfig config) throws IOException {
        Path path = PathUtils.getAgentWorkspace(agentId).resolve("agent.json");
        JsonUtils.write(path, config);
    }

    private String generateUniqueId() {
        Config config = configService.getConfig();
        Set<String> existingIds = config.getAgents() != null && config.getAgents().getProfiles() != null
            ? config.getAgents().getProfiles().keySet()
            : Collections.emptySet();

        for (int i = 0; i < 10; i++) {
            String id = IdGenerator.generateShortId();
            if (!existingIds.contains(id)) {
                return id;
            }
        }
        throw new RuntimeException("Failed to generate unique agent ID");
    }

    private void addAgentRef(String agentId, String workspaceDir) {
        Config config = configService.getConfig();
        if (config.getAgents() == null) {
            config.setAgents(new Config.AgentsConfig());
            config.getAgents().setProfiles(new HashMap<>());
        }
        Config.AgentProfileRef ref = new Config.AgentProfileRef();
        ref.setId(agentId);
        ref.setWorkspaceDir(workspaceDir);
        ref.setEnabled(true);
        config.getAgents().getProfiles().put(agentId, ref);
        configService.save();
    }

    private void initializeWorkspaceFiles(Path workspaceDir, String language) throws IOException {
        String heartbeatContent = language.equals("zh")
            ? "# Heartbeat checklist\n- 扫描收件箱紧急邮件\n- 查看日历\n"
            : "# Heartbeat checklist\n- Scan inbox\n- Check calendar\n";

        Files.writeString(workspaceDir.resolve("HEARTBEAT.md"), heartbeatContent);
        Files.writeString(workspaceDir.resolve("MEMORY.md"), "# Memory\n");
        Files.writeString(workspaceDir.resolve("jobs.json"), "{\"version\":1,\"jobs\":[]}");
        Files.writeString(workspaceDir.resolve("chats.json"), "{\"version\":1,\"chats\":[]}");
    }

    public record AgentSummary(String id, String name, String description, String workspaceDir, boolean enabled) {}
}
