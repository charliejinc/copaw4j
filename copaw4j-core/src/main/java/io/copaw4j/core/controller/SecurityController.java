package io.copaw4j.core.controller;

import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/config/security")
public class SecurityController {

    public SecurityController() {
    }

    // Tool Guard types
    public record ToolGuardRule(
        String id,
        List<String> tools,
        List<String> params,
        String category,
        String severity,
        List<String> patterns,
        List<String> exclude_patterns,
        String description,
        String remediation
    ) {}

    public record ToolGuardConfig(
        boolean enabled,
        List<String> guarded_tools,
        List<String> denied_tools,
        List<ToolGuardRule> custom_rules,
        List<String> disabled_rules
    ) {}

    // File Guard types
    public record FileGuardResponse(
        boolean enabled,
        List<String> paths
    ) {}

    // Skill Scanner types
    public record SkillScannerWhitelistEntry(
        String skill_name,
        String content_hash,
        String added_at
    ) {}

    public record SkillScannerConfig(
        String mode,
        int timeout,
        List<SkillScannerWhitelistEntry> whitelist
    ) {}

    public record BlockedSkillFinding(
        String severity,
        String title,
        String description,
        String file_path,
        Integer line_number,
        String rule_id
    ) {}

    public record BlockedSkillRecord(
        String skill_name,
        String blocked_at,
        String max_severity,
        List<BlockedSkillFinding> findings,
        String content_hash,
        String action
    ) {}

    // Tool Guard endpoints
    @GetMapping("/tool-guard")
    public ResponseEntity<ToolGuardConfig> getToolGuard(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        return ResponseEntity.ok(loadToolGuard(effectiveAgentId));
    }

    @PutMapping("/tool-guard")
    public ResponseEntity<ToolGuardConfig> updateToolGuard(
            @RequestBody ToolGuardConfig config,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        saveToolGuard(effectiveAgentId, config);
        return ResponseEntity.ok(config);
    }

    @GetMapping("/tool-guard/builtin-rules")
    public ResponseEntity<List<ToolGuardRule>> getBuiltinRules() {
        List<ToolGuardRule> rules = List.of(
            new ToolGuardRule(
                "file_read_dangerous",
                List.of("read_file", "read_multiple_files"),
                List.of("dangerous_paths"),
                "file_access",
                "high",
                List.of("C:\\Windows", "/etc/passwd", "~/.ssh"),
                List.of(),
                "Prevents reading from sensitive system paths",
                "Use safe file paths outside of system directories"
            ),
            new ToolGuardRule(
                "file_write_dangerous",
                List.of("write_file", "edit_file"),
                List.of("dangerous_paths"),
                "file_access",
                "critical",
                List.of("C:\\Windows", "/etc/", "~/.ssh", "C:\\Program Files"),
                List.of(),
                "Prevents writing to sensitive system paths",
                "Use safe file paths outside of system directories"
            ),
            new ToolGuardRule(
                "network_dangerous",
                List.of("http_request", "fetch"),
                List.of("internal_ips"),
                "network",
                "medium",
                List.of("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16", "127.0.0.1"),
                List.of(),
                "Prevents network requests to internal infrastructure",
                "Only use public, external APIs"
            )
        );
        return ResponseEntity.ok(rules);
    }

    // File Guard endpoints
    @GetMapping("/file-guard")
    public ResponseEntity<FileGuardResponse> getFileGuard(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        return ResponseEntity.ok(loadFileGuard(effectiveAgentId));
    }

    @PutMapping("/file-guard")
    public ResponseEntity<FileGuardResponse> updateFileGuard(
            @RequestBody FileGuardResponse config,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        saveFileGuard(effectiveAgentId, config);
        return ResponseEntity.ok(config);
    }

    // Skill Scanner endpoints
    @GetMapping("/skill-scanner")
    public ResponseEntity<SkillScannerConfig> getSkillScanner(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        return ResponseEntity.ok(loadSkillScanner(effectiveAgentId));
    }

    @PutMapping("/skill-scanner")
    public ResponseEntity<SkillScannerConfig> updateSkillScanner(
            @RequestBody SkillScannerConfig config,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        saveSkillScanner(effectiveAgentId, config);
        return ResponseEntity.ok(config);
    }

    @GetMapping("/skill-scanner/blocked-history")
    public ResponseEntity<List<BlockedSkillRecord>> getBlockedHistory(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        return ResponseEntity.ok(loadBlockedHistory(effectiveAgentId));
    }

    @DeleteMapping("/skill-scanner/blocked-history")
    public ResponseEntity<Map<String, Boolean>> clearBlockedHistory(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        saveBlockedHistory(effectiveAgentId, new ArrayList<>());
        return ResponseEntity.ok(Map.of("cleared", true));
    }

    @DeleteMapping("/skill-scanner/blocked-history/{index}")
    public ResponseEntity<Map<String, Boolean>> removeBlockedEntry(
            @PathVariable("index") int index,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<BlockedSkillRecord> history = loadBlockedHistory(effectiveAgentId);
        if (index >= 0 && index < history.size()) {
            history.remove(index);
            saveBlockedHistory(effectiveAgentId, history);
        }
        return ResponseEntity.ok(Map.of("removed", true));
    }

    @PostMapping("/skill-scanner/whitelist")
    public ResponseEntity<Map<String, Object>> addToWhitelist(
            @RequestBody Map<String, String> body,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        SkillScannerConfig config = loadSkillScanner(effectiveAgentId);
        String skillName = body.getOrDefault("skill_name", "");
        String contentHash = body.getOrDefault("content_hash", "");

        List<SkillScannerWhitelistEntry> whitelist = new ArrayList<>(config.whitelist());
        whitelist.add(new SkillScannerWhitelistEntry(skillName, contentHash, java.time.Instant.now().toString()));
        SkillScannerConfig updated = new SkillScannerConfig(config.mode(), config.timeout(), whitelist);
        saveSkillScanner(effectiveAgentId, updated);

        return ResponseEntity.ok(Map.of("whitelisted", true, "skill_name", skillName));
    }

    @DeleteMapping("/skill-scanner/whitelist/{skillName}")
    public ResponseEntity<Map<String, Object>> removeFromWhitelist(
            @PathVariable("skillName") String skillName,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        SkillScannerConfig config = loadSkillScanner(effectiveAgentId);

        List<SkillScannerWhitelistEntry> whitelist = config.whitelist().stream()
            .filter(e -> !e.skill_name().equals(skillName))
            .toList();
        SkillScannerConfig updated = new SkillScannerConfig(config.mode(), config.timeout(), whitelist);
        saveSkillScanner(effectiveAgentId, updated);

        return ResponseEntity.ok(Map.of("removed", true, "skill_name", skillName));
    }

    // Private helper methods
    private ToolGuardConfig loadToolGuard(String agentId) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("security_tool_guard.json");
        try {
            if (!configFile.toFile().exists()) {
                return new ToolGuardConfig(false, null, new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
            }
            ToolGuardConfig config = JsonUtils.read(configFile, ToolGuardConfig.class);
            return config != null ? config : new ToolGuardConfig(false, null, new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        } catch (Exception e) {
            log.warn("Failed to load tool guard config: {}", e.getMessage());
            return new ToolGuardConfig(false, null, new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        }
    }

    private void saveToolGuard(String agentId, ToolGuardConfig config) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("security_tool_guard.json");
        try {
            JsonUtils.write(configFile, config);
        } catch (Exception e) {
            log.error("Failed to save tool guard config: {}", e.getMessage());
        }
    }

    private FileGuardResponse loadFileGuard(String agentId) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("security_file_guard.json");
        try {
            if (!configFile.toFile().exists()) {
                return new FileGuardResponse(false, new ArrayList<>());
            }
            FileGuardResponse config = JsonUtils.read(configFile, FileGuardResponse.class);
            return config != null ? config : new FileGuardResponse(false, new ArrayList<>());
        } catch (Exception e) {
            log.warn("Failed to load file guard config: {}", e.getMessage());
            return new FileGuardResponse(false, new ArrayList<>());
        }
    }

    private void saveFileGuard(String agentId, FileGuardResponse config) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("security_file_guard.json");
        try {
            JsonUtils.write(configFile, config);
        } catch (Exception e) {
            log.error("Failed to save file guard config: {}", e.getMessage());
        }
    }

    private SkillScannerConfig loadSkillScanner(String agentId) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("security_skill_scanner.json");
        try {
            if (!configFile.toFile().exists()) {
                return new SkillScannerConfig("off", 30, new ArrayList<>());
            }
            SkillScannerConfig config = JsonUtils.read(configFile, SkillScannerConfig.class);
            return config != null ? config : new SkillScannerConfig("off", 30, new ArrayList<>());
        } catch (Exception e) {
            log.warn("Failed to load skill scanner config: {}", e.getMessage());
            return new SkillScannerConfig("off", 30, new ArrayList<>());
        }
    }

    private void saveSkillScanner(String agentId, SkillScannerConfig config) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("security_skill_scanner.json");
        try {
            JsonUtils.write(configFile, config);
        } catch (Exception e) {
            log.error("Failed to save skill scanner config: {}", e.getMessage());
        }
    }

    private List<BlockedSkillRecord> loadBlockedHistory(String agentId) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("security_blocked_history.json");
        try {
            if (!configFile.toFile().exists()) {
                return new ArrayList<>();
            }
            BlockedSkillRecord[] array = JsonUtils.read(configFile, BlockedSkillRecord[].class);
            return array != null ? Arrays.asList(array) : new ArrayList<>();
        } catch (Exception e) {
            log.warn("Failed to load blocked history: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    private void saveBlockedHistory(String agentId, List<BlockedSkillRecord> history) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("security_blocked_history.json");
        try {
            JsonUtils.write(configFile, history);
        } catch (Exception e) {
            log.error("Failed to save blocked history: {}", e.getMessage());
        }
    }
}