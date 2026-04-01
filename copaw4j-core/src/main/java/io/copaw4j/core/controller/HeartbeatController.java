package io.copaw4j.core.controller;

import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;

@Slf4j
@RestController
@RequestMapping("/api/config/heartbeat")
public class HeartbeatController {

    public HeartbeatController() {
    }

    public record HeartbeatConfig(
        boolean enabled,
        int intervalHours,
        String replyTarget,
        boolean silent,
        String activeStartHour,
        String activeEndHour
    ) {}

    @GetMapping
    public ResponseEntity<HeartbeatConfig> getHeartbeatConfig(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        return ResponseEntity.ok(loadConfig(effectiveAgentId));
    }

    @PutMapping
    public ResponseEntity<HeartbeatConfig> updateHeartbeatConfig(
            @RequestBody HeartbeatConfig config,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        saveConfig(effectiveAgentId, config);
        return ResponseEntity.ok(config);
    }

    private HeartbeatConfig loadConfig(String agentId) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("heartbeat_config.json");
        try {
            if (!configFile.toFile().exists()) {
                return new HeartbeatConfig(false, 6, "silent", true, null, null);
            }
            HeartbeatConfig config = JsonUtils.read(configFile, HeartbeatConfig.class);
            return config != null ? config : new HeartbeatConfig(false, 6, "silent", true, null, null);
        } catch (Exception e) {
            log.warn("Failed to load heartbeat config for agent {}: {}", agentId, e.getMessage());
            return new HeartbeatConfig(false, 6, "silent", true, null, null);
        }
    }

    private void saveConfig(String agentId, HeartbeatConfig config) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("heartbeat_config.json");
        try {
            JsonUtils.write(configFile, config);
        } catch (Exception e) {
            log.error("Failed to save heartbeat config for agent {}: {}", agentId, e.getMessage());
        }
    }
}