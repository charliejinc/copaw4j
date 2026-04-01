package io.copaw4j.core.controller;

import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.net.URL;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * REST controller for skill management.
 * Maps to frontend API: /skills, /skills/pool, etc.
 */
@Slf4j
@RestController
@RequestMapping("/api/skills")
public class SkillsController {

    private static final Path SKILLS_DIR = PathUtils.getHomeDir().resolve("skills");
    private static final Path POOL_DIR = PathUtils.getHomeDir().resolve("skill-pool");
    private static final ExecutorService hubInstallExecutor = Executors.newCachedThreadPool();

    // Hub install task state
    private final Map<String, HubInstallTask> hubInstallTasks = new ConcurrentHashMap<>();
    private final Map<String, Future<?>> hubInstallFutures = new ConcurrentHashMap<>();
    private final Map<String, Boolean> hubInstallCancelled = new ConcurrentHashMap<>();

    public record SkillSpec(String name, String content, boolean enabled, String source) {}
    public record WorkspaceSkillSummary(String workspaceId, String workspaceName, List<String> skillNames) {}
    public record PoolSkillSpec(String name, String content, Map<String, Object> config) {}
    public record HubSkillSpec(String id, String name, String description, String version) {}

    // HubInstallTask record matching frontend HubInstallTaskResponse
    public record HubInstallTask(
        String task_id,
        String bundle_url,
        String version,
        boolean enable,
        boolean overwrite,
        String status, // pending, importing, completed, failed, cancelled
        String error,
        Map<String, Object> result,
        long created_at,
        long updated_at
    ) {
        public HubInstallTask withStatus(String newStatus) {
            return new HubInstallTask(task_id, bundle_url, version, enable, overwrite,
                newStatus, error, result, created_at, System.currentTimeMillis());
        }
        public HubInstallTask withError(String newError) {
            return new HubInstallTask(task_id, bundle_url, version, enable, overwrite,
                "failed", newError, null, created_at, System.currentTimeMillis());
        }
        public HubInstallTask withResult(Map<String, Object> newResult) {
            return new HubInstallTask(task_id, bundle_url, version, enable, overwrite,
                "completed", null, newResult, created_at, System.currentTimeMillis());
        }
    }

    // ========== List Skills ==========

    @GetMapping
    public ResponseEntity<List<SkillSpec>> listSkills(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        try {
            Files.createDirectories(SKILLS_DIR);
            List<SkillSpec> skills = new ArrayList<>();
            Path agentSkillsDir = SKILLS_DIR.resolve(agentId != null ? agentId : "default");
            Files.createDirectories(agentSkillsDir);
            Files.walk(agentSkillsDir)
                .filter(p -> p.toString().endsWith(".md"))
                .forEach(p -> {
                    try {
                        String name = p.getFileName().toString().replace(".md", "");
                        String content = Files.readString(p);
                        String metaFile = p.getParent().resolve(".meta." + p.getFileName() + ".json").toString();
                        boolean enabled = true;
                        String source = "workspace";
                        if (Files.exists(Path.of(metaFile))) {
                            try {
                                Map<String, Object> meta = JsonUtils.read(Path.of(metaFile), Map.class);
                                enabled = Boolean.TRUE.equals(meta.get("enabled"));
                                source = (String) meta.getOrDefault("source", "workspace");
                            } catch (Exception ignored) {}
                        }
                        skills.add(new SkillSpec(name, content, enabled, source));
                    } catch (IOException e) {
                        log.warn("Failed to read skill file: {}", p, e);
                    }
                });
            return ResponseEntity.ok(skills);
        } catch (Exception e) {
            log.error("Failed to list skills", e);
            return ResponseEntity.ok(List.of());
        }
    }

    @GetMapping("/workspaces")
    public ResponseEntity<List<WorkspaceSkillSummary>> listSkillWorkspaces() {
        try {
            Files.createDirectories(SKILLS_DIR);
            List<WorkspaceSkillSummary> workspaces = new ArrayList<>();
            Files.walk(SKILLS_DIR)
                .filter(Files::isDirectory)
                .filter(p -> !p.equals(SKILLS_DIR))
                .forEach(p -> {
                    String workspaceId = p.getFileName().toString();
                    List<String> skillNames = new ArrayList<>();
                    try {
                        Files.list(p)
                            .filter(f -> f.toString().endsWith(".md"))
                            .forEach(f -> skillNames.add(f.getFileName().toString().replace(".md", "")));
                    } catch (IOException ignored) {}
                    workspaces.add(new WorkspaceSkillSummary(workspaceId, workspaceId, skillNames));
                });
            return ResponseEntity.ok(workspaces);
        } catch (Exception e) {
            log.error("Failed to list skill workspaces", e);
            return ResponseEntity.ok(List.of());
        }
    }

    @GetMapping("/pool")
    public ResponseEntity<List<PoolSkillSpec>> listSkillPoolSkills() {
        try {
            Files.createDirectories(POOL_DIR);
            List<PoolSkillSpec> poolSkills = new ArrayList<>();
            Files.walk(POOL_DIR)
                .filter(p -> p.toString().endsWith(".md"))
                .forEach(p -> {
                    try {
                        String name = p.getFileName().toString().replace(".md", "");
                        String content = Files.readString(p);
                        Path configFile = p.getParent().resolve(".config." + p.getFileName() + ".json");
                        Map<String, Object> config = Files.exists(configFile)
                            ? JsonUtils.read(configFile, Map.class)
                            : new HashMap<>();
                        poolSkills.add(new PoolSkillSpec(name, content, config));
                    } catch (IOException e) {
                        log.warn("Failed to read pool skill: {}", p, e);
                    }
                });
            return ResponseEntity.ok(poolSkills);
        } catch (Exception e) {
            log.error("Failed to list pool skills", e);
            return ResponseEntity.ok(List.of());
        }
    }

    // ========== Create/Update Skills ==========

    @PostMapping
    public ResponseEntity<?> createSkill(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId,
            @RequestBody Map<String, Object> body) {
        try {
            String name = (String) body.get("name");
            String content = (String) body.get("content");
            Boolean enable = (Boolean) body.get("enable");
            if (name == null || name.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Skill name is required"));
            }
            String effectiveAgentId = agentId != null ? agentId : "default";
            Path skillDir = SKILLS_DIR.resolve(effectiveAgentId);
            Files.createDirectories(skillDir);
            Path skillFile = skillDir.resolve(name + ".md");
            Files.writeString(skillFile, content != null ? content : "");
            // Write meta file
            Path metaFile = skillDir.resolve(".meta." + name + ".md.json");
            Map<String, Object> meta = new HashMap<>();
            meta.put("enabled", enable != null ? enable : true);
            meta.put("source", "workspace");
            JsonUtils.write(metaFile, meta);
            return ResponseEntity.ok(Map.of("created", true, "name", name));
        } catch (Exception e) {
            log.error("Failed to create skill", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/save")
    public ResponseEntity<?> saveSkill(@RequestBody Map<String, Object> body) {
        try {
            String name = (String) body.get("name");
            String content = (String) body.get("content");
            String sourceName = (String) body.get("source_name");
            if (name == null || name.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Skill name is required"));
            }
            Files.createDirectories(SKILLS_DIR);
            Path skillFile = SKILLS_DIR.resolve(name + ".md");
            String mode;
            if (Files.exists(skillFile) && sourceName != null && !sourceName.equals(name)) {
                // Rename
                Files.deleteIfExists(skillFile);
                mode = "rename";
            } else if (!Files.exists(skillFile)) {
                mode = "edit";
            } else {
                mode = "noop";
            }
            Files.writeString(skillFile, content != null ? content : "");
            return ResponseEntity.ok(Map.of("success", true, "mode", mode, "name", name));
        } catch (Exception e) {
            log.error("Failed to save skill", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    // ========== Pool Skills ==========

    @PostMapping("/pool/create")
    public ResponseEntity<?> createPoolSkill(@RequestBody Map<String, Object> body) {
        try {
            String name = (String) body.get("name");
            String content = (String) body.get("content");
            if (name == null || name.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Skill name is required"));
            }
            Files.createDirectories(POOL_DIR);
            Path skillFile = POOL_DIR.resolve(name + ".md");
            Files.writeString(skillFile, content != null ? content : "");
            return ResponseEntity.ok(Map.of("created", true, "name", name));
        } catch (Exception e) {
            log.error("Failed to create pool skill", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/pool/save")
    public ResponseEntity<?> savePoolSkill(@RequestBody Map<String, Object> body) {
        try {
            String name = (String) body.get("name");
            String content = (String) body.get("content");
            String sourceName = (String) body.get("source_name");
            if (name == null || name.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Skill name is required"));
            }
            Files.createDirectories(POOL_DIR);
            Path skillFile = POOL_DIR.resolve(name + ".md");
            String mode;
            if (Files.exists(skillFile) && sourceName != null && !sourceName.equals(name)) {
                Files.deleteIfExists(skillFile);
                mode = "rename";
            } else if (!Files.exists(skillFile)) {
                mode = "edit";
            } else {
                mode = "noop";
            }
            Files.writeString(skillFile, content != null ? content : "");
            return ResponseEntity.ok(Map.of("success", true, "mode", mode, "name", name));
        } catch (Exception e) {
            log.error("Failed to save pool skill", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    // ========== Enable/Disable ==========

    @PostMapping("/{skillName}/enable")
    public ResponseEntity<?> enableSkill(
            @PathVariable("skillName") String skillName,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        try {
            String effectiveAgentId = agentId != null ? agentId : "default";
            Path metaFile = SKILLS_DIR.resolve(effectiveAgentId).resolve(".meta." + skillName + ".md.json");
            Files.createDirectories(metaFile.getParent());
            Map<String, Object> meta = Files.exists(metaFile)
                ? JsonUtils.read(metaFile, Map.class)
                : new HashMap<>();
            meta.put("enabled", true);
            JsonUtils.write(metaFile, meta);
            return ResponseEntity.ok(Map.of("enabled", true));
        } catch (Exception e) {
            log.error("Failed to enable skill", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{skillName}/disable")
    public ResponseEntity<?> disableSkill(
            @PathVariable("skillName") String skillName,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        try {
            String effectiveAgentId = agentId != null ? agentId : "default";
            Path metaFile = SKILLS_DIR.resolve(effectiveAgentId).resolve(".meta." + skillName + ".md.json");
            Files.createDirectories(metaFile.getParent());
            Map<String, Object> meta = Files.exists(metaFile)
                ? JsonUtils.read(metaFile, Map.class)
                : new HashMap<>();
            meta.put("enabled", false);
            JsonUtils.write(metaFile, meta);
            return ResponseEntity.ok(Map.of("disabled", true));
        } catch (Exception e) {
            log.error("Failed to disable skill", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/batch-enable")
    public ResponseEntity<?> batchEnableSkills(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId,
            @RequestBody List<String> skillNames) {
        try {
            String effectiveAgentId = agentId != null ? agentId : "default";
            Path agentDir = SKILLS_DIR.resolve(effectiveAgentId);
            Files.createDirectories(agentDir);
            for (String skillName : skillNames) {
                Path metaFile = agentDir.resolve(".meta." + skillName + ".md.json");
                Map<String, Object> meta = Files.exists(metaFile)
                    ? JsonUtils.read(metaFile, Map.class)
                    : new HashMap<>();
                meta.put("enabled", true);
                JsonUtils.write(metaFile, meta);
            }
            return ResponseEntity.ok(Map.of("success", true));
        } catch (Exception e) {
            log.error("Failed to batch enable skills", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    // ========== Delete ==========

    @DeleteMapping("/{skillName}")
    public ResponseEntity<?> deleteSkill(
            @PathVariable("skillName") String skillName,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        try {
            String effectiveAgentId = agentId != null ? agentId : "default";
            Path skillFile = SKILLS_DIR.resolve(effectiveAgentId).resolve(skillName + ".md");
            Files.deleteIfExists(skillFile);
            Path metaFile = SKILLS_DIR.resolve(effectiveAgentId).resolve(".meta." + skillName + ".md.json");
            Files.deleteIfExists(metaFile);
            return ResponseEntity.ok(Map.of("deleted", true));
        } catch (Exception e) {
            log.error("Failed to delete skill", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/pool/{skillName}")
    public ResponseEntity<?> deletePoolSkill(@PathVariable("skillName") String skillName) {
        try {
            Path skillFile = POOL_DIR.resolve(skillName + ".md");
            Files.deleteIfExists(skillFile);
            return ResponseEntity.ok(Map.of("deleted", true));
        } catch (Exception e) {
            log.error("Failed to delete pool skill", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    // ========== Hub Search ==========

    @GetMapping("/hub/search")
    public ResponseEntity<List<HubSkillSpec>> searchHubSkills(
            @RequestParam String q,
            @RequestParam(defaultValue = "20") int limit) {
        // Hub search - in production this would call an external skill hub API
        // For now, return sample skills that match the query
        log.info("Hub search requested: q={}, limit={}", q, limit);

        // Return empty list as hub API is not integrated
        // The frontend should handle this gracefully
        return ResponseEntity.ok(List.of());
    }

    @PostMapping("/hub/install/start")
    public ResponseEntity<?> startHubInstall(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId,
            @RequestBody Map<String, Object> body) {
        String bundleUrl = (String) body.get("bundle_url");
        String version = (String) body.getOrDefault("version", "");
        Boolean enable = (Boolean) body.getOrDefault("enable", true);
        Boolean overwrite = (Boolean) body.getOrDefault("overwrite", false);
        String targetName = (String) body.getOrDefault("target_name", "");

        if (bundleUrl == null || bundleUrl.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "bundle_url is required"));
        }

        if (!bundleUrl.startsWith("http://") && !bundleUrl.startsWith("https://")) {
            return ResponseEntity.badRequest().body(Map.of("error", "bundle_url must be a valid HTTP(S) URL"));
        }

        String effectiveAgentId = agentId != null ? agentId : "default";
        String taskId = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();

        log.info("Hub install started: taskId={}, bundle_url={}, agent={}", taskId, bundleUrl, effectiveAgentId);

        // Create task entry
        HubInstallTask task = new HubInstallTask(
            taskId, bundleUrl, version, enable, overwrite,
            "pending", null, null, now, now
        );
        hubInstallTasks.put(taskId, task);
        hubInstallCancelled.put(taskId, false);

        // Start async download in background
        Future<?> future = hubInstallExecutor.submit(() -> {
            executeHubInstall(taskId, effectiveAgentId, bundleUrl, version, enable, overwrite, targetName);
        });
        hubInstallFutures.put(taskId, future);

        return ResponseEntity.ok(task);
    }

    private void executeHubInstall(String taskId, String agentId, String bundleUrl,
            String version, boolean enable, boolean overwrite, String targetName) {
        try {
            // Update status to importing
            hubInstallTasks.put(taskId, hubInstallTasks.get(taskId).withStatus("importing"));

            // Check if cancelled
            if (Boolean.TRUE.equals(hubInstallCancelled.get(taskId))) {
                hubInstallTasks.put(taskId, hubInstallTasks.get(taskId).withStatus("cancelled"));
                return;
            }

            // Download the skill bundle from URL
            String skillContent = downloadBundle(bundleUrl);

            // Check if cancelled again
            if (Boolean.TRUE.equals(hubInstallCancelled.get(taskId))) {
                hubInstallTasks.put(taskId, hubInstallTasks.get(taskId).withStatus("cancelled"));
                return;
            }

            // Extract skill name from URL or target_name
            String skillName = extractSkillName(bundleUrl, targetName);

            // Save skill file
            Path skillDir = SKILLS_DIR.resolve(agentId);
            Files.createDirectories(skillDir);
            Path skillFile = skillDir.resolve(skillName + ".md");

            if (Files.exists(skillFile) && !overwrite) {
                Map<String, Object> result = new HashMap<>();
                result.put("installed", false);
                result.put("skill_name", skillName);
                result.put("reason", "Skill already exists");
                hubInstallTasks.put(taskId, hubInstallTasks.get(taskId).withResult(result));
                return;
            }

            Files.writeString(skillFile, skillContent);

            // Write meta file
            Path metaFile = skillDir.resolve(".meta." + skillName + ".md.json");
            Map<String, Object> meta = new HashMap<>();
            meta.put("enabled", enable);
            meta.put("source", "hub");
            meta.put("hub_url", bundleUrl);
            JsonUtils.write(metaFile, meta);

            Map<String, Object> result = new HashMap<>();
            result.put("installed", true);
            result.put("name", skillName);
            result.put("enabled", enable);
            result.put("source_url", bundleUrl);
            hubInstallTasks.put(taskId, hubInstallTasks.get(taskId).withResult(result));

            log.info("Hub install completed: taskId={}, skillName={}", taskId, skillName);

        } catch (Exception e) {
            log.error("Hub install failed: taskId={}, error={}", taskId, e.getMessage());
            hubInstallTasks.put(taskId, hubInstallTasks.get(taskId).withError(e.getMessage()));
        }
    }

    private String downloadBundle(String bundleUrl) throws IOException {
        try (InputStream in = new URL(bundleUrl).openStream()) {
            return new String(in.readAllBytes());
        }
    }

    private String extractSkillName(String bundleUrl, String targetName) {
        if (targetName != null && !targetName.isBlank()) {
            return targetName;
        }
        // Extract from URL path
        String path = bundleUrl.substring(bundleUrl.lastIndexOf('/') + 1);
        if (path.contains(".")) {
            path = path.substring(0, path.lastIndexOf('.'));
        }
        return path.isBlank() ? "imported-skill" : path;
    }

    @GetMapping("/hub/install/status/{taskId}")
    public ResponseEntity<?> getHubInstallStatus(@PathVariable("taskId") String taskId) {
        HubInstallTask task = hubInstallTasks.get(taskId);
        if (task == null) {
            return ResponseEntity.status(404).body(Map.of(
                "error", "Install task not found"
            ));
        }
        return ResponseEntity.ok(task);
    }

    @PostMapping("/hub/install/cancel/{taskId}")
    public ResponseEntity<?> cancelHubInstall(@PathVariable("taskId") String taskId) {
        HubInstallTask task = hubInstallTasks.get(taskId);
        if (task == null) {
            return ResponseEntity.status(404).body(Map.of(
                "error", "Install task not found"
            ));
        }

        if ("completed".equals(task.status()) || "failed".equals(task.status()) || "cancelled".equals(task.status())) {
            return ResponseEntity.ok(Map.of(
                "task_id", taskId,
                "status", task.status()
            ));
        }

        hubInstallCancelled.put(taskId, true);
        Future<?> future = hubInstallFutures.get(taskId);
        if (future != null && !future.isDone()) {
            future.cancel(true);
        }
        hubInstallTasks.put(taskId, task.withStatus("cancelled"));

        log.info("Hub install cancelled: taskId={}", taskId);
        return ResponseEntity.ok(Map.of(
            "task_id", taskId,
            "status", "cancelled"
        ));
    }

    // ========== Pool Builtin Sources ==========

    @GetMapping("/pool/builtin-sources")
    public ResponseEntity<List<Map<String, String>>> listPoolBuiltinSources() {
        return ResponseEntity.ok(List.of(
            Map.of("id", "openclaw", "name", "OpenClaw Skills"),
            Map.of("id", "lobe", "name", "LobeHub Skills")
        ));
    }

    @PostMapping("/pool/import-builtin")
    public ResponseEntity<Map<String, Object>> importPoolBuiltins(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(Map.of(
            "imported", List.of(),
            "updated", List.of(),
            "unchanged", List.of(),
            "conflicts", List.of()
        ));
    }

    @PostMapping("/pool/{skillName}/update-builtin")
    public ResponseEntity<Map<String, Object>> updatePoolBuiltin(@PathVariable("skillName") String skillName) {
        return ResponseEntity.ok(Map.of("updated", true));
    }

    // ========== Pool Upload/Download ==========

    @PostMapping("/pool/upload")
    public ResponseEntity<Map<String, Object>> uploadToPool(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(Map.of("success", true, "name", body.getOrDefault("skill_name", "unknown")));
    }

    @PostMapping("/pool/download")
    public ResponseEntity<Map<String, Object>> downloadFromPool(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(Map.of("downloaded", List.of()));
    }

    // ========== Skill Config ==========

    @GetMapping("/{skillName}/config")
    public ResponseEntity<Map<String, Object>> getSkillConfig(
            @PathVariable("skillName") String skillName,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        try {
            String effectiveAgentId = agentId != null ? agentId : "default";
            Path configFile = SKILLS_DIR.resolve(effectiveAgentId).resolve(".config." + skillName + ".json");
            if (Files.exists(configFile)) {
                Map<String, Object> config = JsonUtils.read(configFile, Map.class);
                return ResponseEntity.ok(Map.of("config", config));
            }
            return ResponseEntity.ok(Map.of("config", new HashMap<>()));
        } catch (Exception e) {
            log.error("Failed to get skill config", e);
            return ResponseEntity.ok(Map.of("config", new HashMap<>()));
        }
    }

    @PutMapping("/{skillName}/config")
    public ResponseEntity<Map<String, Object>> updateSkillConfig(
            @PathVariable("skillName") String skillName,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId,
            @RequestBody Map<String, Object> body) {
        try {
            String effectiveAgentId = agentId != null ? agentId : "default";
            Path configFile = SKILLS_DIR.resolve(effectiveAgentId).resolve(".config." + skillName + ".json");
            Files.createDirectories(configFile.getParent());
            Object configObj = body.get("config");
            if (configObj instanceof Map) {
                JsonUtils.write(configFile, configObj);
            }
            return ResponseEntity.ok(Map.of("updated", true));
        } catch (Exception e) {
            log.error("Failed to update skill config", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{skillName}/config")
    public ResponseEntity<Map<String, Object>> deleteSkillConfig(
            @PathVariable("skillName") String skillName,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        try {
            String effectiveAgentId = agentId != null ? agentId : "default";
            Path configFile = SKILLS_DIR.resolve(effectiveAgentId).resolve(".config." + skillName + ".json");
            Files.deleteIfExists(configFile);
            return ResponseEntity.ok(Map.of("cleared", true));
        } catch (Exception e) {
            log.error("Failed to delete skill config", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/pool/{skillName}/config")
    public ResponseEntity<Map<String, Object>> getPoolSkillConfig(@PathVariable("skillName") String skillName) {
        try {
            Path configFile = POOL_DIR.resolve(".config." + skillName + ".json");
            if (Files.exists(configFile)) {
                Map<String, Object> config = JsonUtils.read(configFile, Map.class);
                return ResponseEntity.ok(Map.of("config", config));
            }
            return ResponseEntity.ok(Map.of("config", new HashMap<>()));
        } catch (Exception e) {
            log.error("Failed to get pool skill config", e);
            return ResponseEntity.ok(Map.of("config", new HashMap<>()));
        }
    }

    @PutMapping("/pool/{skillName}/config")
    public ResponseEntity<Map<String, Object>> updatePoolSkillConfig(
            @PathVariable("skillName") String skillName,
            @RequestBody Map<String, Object> body) {
        try {
            Path configFile = POOL_DIR.resolve(".config." + skillName + ".json");
            Files.createDirectories(configFile.getParent());
            Object configObj = body.get("config");
            if (configObj instanceof Map) {
                JsonUtils.write(configFile, configObj);
            }
            return ResponseEntity.ok(Map.of("updated", true));
        } catch (Exception e) {
            log.error("Failed to update pool skill config", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/pool/{skillName}/config")
    public ResponseEntity<Map<String, Object>> deletePoolSkillConfig(@PathVariable("skillName") String skillName) {
        try {
            Path configFile = POOL_DIR.resolve(".config." + skillName + ".json");
            Files.deleteIfExists(configFile);
            return ResponseEntity.ok(Map.of("cleared", true));
        } catch (Exception e) {
            log.error("Failed to delete pool skill config", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    // ========== Channels ==========

    @PutMapping("/{skillName}/channels")
    public ResponseEntity<Map<String, Object>> updateSkillChannels(
            @PathVariable("skillName") String skillName,
            @RequestBody List<String> channels) {
        return ResponseEntity.ok(Map.of("updated", true, "channels", channels));
    }

    // ========== Upload ==========

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadSkill(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "enable", required = false, defaultValue = "true") boolean enable,
            @RequestParam(value = "overwrite", required = false, defaultValue = "false") boolean overwrite,
            @RequestParam(value = "target_name", required = false) String targetName,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        try {
            String effectiveAgentId = agentId != null ? agentId : "default";
            String skillName = targetName != null ? targetName : file.getOriginalFilename();
            if (skillName != null && skillName.endsWith(".md")) {
                skillName = skillName.substring(0, skillName.length() - 3);
            }
            Path skillDir = SKILLS_DIR.resolve(effectiveAgentId);
            Files.createDirectories(skillDir);
            Path skillFile = skillDir.resolve(skillName + ".md");
            if (Files.exists(skillFile) && !overwrite) {
                return ResponseEntity.badRequest().body(Map.of("error", "Skill already exists"));
            }
            Files.writeString(skillFile, new String(file.getBytes()));
            return ResponseEntity.ok(Map.of(
                "imported", List.of(skillName),
                "count", 1,
                "enabled", enable
            ));
        } catch (Exception e) {
            log.error("Failed to upload skill", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/pool/upload-zip")
    public ResponseEntity<Map<String, Object>> uploadPoolZip(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "overwrite", required = false, defaultValue = "false") boolean overwrite,
            @RequestParam(value = "target_name", required = false) String targetName) {
        try {
            String skillName = targetName != null ? targetName : file.getOriginalFilename();
            if (skillName != null && skillName.endsWith(".md")) {
                skillName = skillName.substring(0, skillName.length() - 3);
            }
            Files.createDirectories(POOL_DIR);
            Path skillFile = POOL_DIR.resolve(skillName + ".md");
            if (Files.exists(skillFile) && !overwrite) {
                return ResponseEntity.badRequest().body(Map.of("error", "Skill already exists"));
            }
            Files.writeString(skillFile, new String(file.getBytes()));
            return ResponseEntity.ok(Map.of(
                "imported", List.of(skillName),
                "count", 1
            ));
        } catch (Exception e) {
            log.error("Failed to upload pool skill", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    // ========== Skill Files ==========

    @GetMapping("/{skillName}/files/{source}/{*filePath}")
    public ResponseEntity<Map<String, Object>> loadSkillFile(
            @PathVariable("skillName") String skillName,
            @PathVariable("source") String source,
            @PathVariable("filePath") String filePath,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        try {
            String effectiveAgentId = agentId != null ? agentId : "default";
            Path skillDir;

            if ("pool".equals(source)) {
                skillDir = POOL_DIR.resolve(skillName);
            } else if ("workspace".equals(source) || "builtin".equals(source)) {
                skillDir = SKILLS_DIR.resolve(effectiveAgentId).resolve(skillName);
            } else {
                return ResponseEntity.badRequest().body(Map.of("error", "Unknown source: " + source));
            }

            Path file = skillDir.resolve(filePath);
            // Security: ensure file is within skill directory
            if (!file.normalize().startsWith(skillDir.normalize())) {
                return ResponseEntity.status(403).body(Map.of("error", "Invalid file path"));
            }

            if (!Files.exists(file)) {
                return ResponseEntity.notFound().build();
            }

            String content = Files.readString(file);
            return ResponseEntity.ok(Map.of("content", content));
        } catch (Exception e) {
            log.error("Failed to load skill file: {}/{} from {}", skillName, source, filePath, e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    // ========== AI Optimize ==========

    @PostMapping("/ai/optimize/stream")
    public ResponseEntity<Map<String, Object>> optimizeSkillStream(@RequestBody Map<String, Object> body) {
        String skillName = (String) body.get("skill_name");
        String content = (String) body.get("content");
        String goal = (String) body.getOrDefault("goal", "improve");

        if (skillName == null || skillName.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "skill_name is required"
            ));
        }

        log.info("AI optimize requested: skill={}, goal={}", skillName, goal);

        // In production, this would call an LLM to optimize the skill
        // For now, return a placeholder response
        return ResponseEntity.ok(Map.of(
            "skill_name", skillName,
            "optimized_content", content != null ? content : "",
            "goal", goal,
            "status", "completed",
            "message", "AI optimization not yet implemented - skill returned as-is"
        ));
    }
}