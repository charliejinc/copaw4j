package io.copaw4j.core.controller;

import io.copaw4j.core.service.AgentService;
import io.copaw4j.core.service.MdFileService;
import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/agent")
public class AgentScopedController {

    private final AgentService agentService;
    private final MdFileService mdFileService;

    public AgentScopedController(AgentService agentService, MdFileService mdFileService) {
        this.agentService = agentService;
        this.mdFileService = mdFileService;
    }

    // Agent ID is passed via header X-Agent-Id

    @GetMapping("/files")
    public ResponseEntity<List<Map<String, Object>>> listWorkingFiles(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) throws Exception {
        String effectiveAgentId = agentId != null ? agentId : "default";
        Path workspaceDir = PathUtils.getAgentWorkspace(effectiveAgentId);
        List<Map<String, Object>> files = new ArrayList<>();

        if (Files.exists(workspaceDir)) {
            Files.list(workspaceDir)
                .filter(p -> p.toString().endsWith(".md"))
                .filter(p -> !p.getFileName().toString().equals("MEMORY.md")) // 排除 MEMORY.md
                .forEach(p -> {
                    try {
                        long size = Files.size(p);
                        long modified = Files.getLastModifiedTime(p).toMillis();
                        files.add(Map.of(
                            "name", p.getFileName().toString(),
                            "path", p.toString(),
                            "size", size,
                            "modified", modified
                        ));
                    } catch (Exception e) {
                        log.warn("Failed to get file info: {}", p, e);
                    }
                });
        }
        return ResponseEntity.ok(files);
    }

    @GetMapping("/files/{mdName}")
    public ResponseEntity<?> readWorkingFile(
        @PathVariable("mdName") String mdName,
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) {
        try {
            String effectiveAgentId = agentId != null ? agentId : "default";
            Path workspaceDir = PathUtils.getAgentWorkspace(effectiveAgentId);
            Path filePath = workspaceDir.resolve(mdName);
            log.info("readWorkingFile: agentId={}, mdName={}, filePath={}", effectiveAgentId, mdName, filePath);

            // 安全检查：确保文件在 workspace 内
            if (!filePath.normalize().startsWith(workspaceDir.normalize())) {
                return ResponseEntity.status(403).body(Map.of("error", "Invalid file path"));
            }

            if (!Files.exists(filePath)) {
                return ResponseEntity.notFound().build();
            }

            String content = Files.readString(filePath);
            log.info("readWorkingFile: success, content length={}", content.length());
            return ResponseEntity.ok(Map.of("content", content, "name", mdName));
        } catch (Exception e) {
            log.error("readWorkingFile error: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/files/{mdName}")
    public ResponseEntity<?> writeWorkingFile(
        @PathVariable("mdName") String mdName,
        @RequestBody Map<String, String> body,
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) throws Exception {
        String effectiveAgentId = agentId != null ? agentId : "default";
        Path workspaceDir = PathUtils.getAgentWorkspace(effectiveAgentId);
        Path filePath = workspaceDir.resolve(mdName);

        // 安全检查：确保文件在 workspace 内
        if (!filePath.normalize().startsWith(workspaceDir.normalize())) {
            return ResponseEntity.status(403).body(Map.of("error", "Invalid file path"));
        }

        String content = body.getOrDefault("content", "");
        Files.writeString(filePath, content);
        return ResponseEntity.ok(Map.of("written", true, "name", mdName, "size", content.length()));
    }

    @GetMapping("/memory")
    public ResponseEntity<List<Map<String, Object>>> listMemoryFiles(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) throws Exception {
        String effectiveAgentId = agentId != null ? agentId : "default";
        Path memoryDir = PathUtils.getAgentWorkspace(effectiveAgentId).resolve("memory");
        List<Map<String, Object>> files = new ArrayList<>();

        if (Files.exists(memoryDir)) {
            Files.walk(memoryDir)
                .filter(Files::isRegularFile)
                .forEach(p -> {
                    try {
                        long size = Files.size(p);
                        long modified = Files.getLastModifiedTime(p).toMillis();
                        String relativePath = memoryDir.relativize(p).toString();
                        files.add(Map.of(
                            "name", p.getFileName().toString(),
                            "path", p.toString(),
                            "relativePath", relativePath,
                            "size", size,
                            "modified", modified
                        ));
                    } catch (Exception e) {
                        log.warn("Failed to get memory file info: {}", p, e);
                    }
                });
        }
        return ResponseEntity.ok(files);
    }

    @GetMapping("/language")
    public ResponseEntity<Map<String, String>> getAgentLanguage(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) throws Exception {
        String effectiveAgentId = agentId != null ? agentId : "default";
        String language = "zh"; // 默认语言
        try {
            Path configPath = PathUtils.getAgentWorkspace(effectiveAgentId).resolve("agent.json");
            if (configPath.toFile().exists()) {
                Map<String, Object> config = JsonUtils.read(configPath, Map.class);
                Object lang = config.get("language");
                if (lang != null) {
                    language = lang.toString();
                }
            }
        } catch (Exception e) {
            log.warn("Failed to load language for agent {}, using default", effectiveAgentId);
        }
        return ResponseEntity.ok(Map.of("language", language, "agent_id", effectiveAgentId));
    }

    @PutMapping("/language")
    public ResponseEntity<?> updateAgentLanguage(
        @RequestBody Map<String, String> body,
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) throws Exception {
        String effectiveAgentId = agentId != null ? agentId : "default";
        String language = body.getOrDefault("language", "zh");
        Path workspaceDir = PathUtils.getAgentWorkspace(effectiveAgentId);

        // 更新 agent.json
        Path configPath = workspaceDir.resolve("agent.json");
        Map<String, Object> config;
        if (configPath.toFile().exists()) {
            config = JsonUtils.read(configPath, Map.class);
        } else {
            config = new HashMap<>();
        }
        config.put("language", language);
        JsonUtils.write(configPath, config);

        return ResponseEntity.ok(Map.of("language", language, "copied_files", new ArrayList<String>(), "agent_id", effectiveAgentId));
    }

    // Transcription providers
    @GetMapping("/transcription-providers")
    public ResponseEntity<Map<String, Object>> getTranscriptionProviders(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        Map<String, Object> config = loadAgentConfig(effectiveAgentId);
        return ResponseEntity.ok(Map.of(
            "providers", List.of(
                Map.of("id", "openai", "name", "OpenAI", "available", true),
                Map.of("id", "ollama", "name", "Ollama", "available", false)
            ),
            "configured_provider_id", config.getOrDefault("transcription_provider", "")
        ));
    }

    @PutMapping("/transcription-provider")
    public ResponseEntity<Map<String, Object>> updateTranscriptionProvider(
        @RequestBody Map<String, String> body,
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        String providerId = body.getOrDefault("provider_id", "");
        return ResponseEntity.ok(Map.of("provider_id", providerId));
    }

    @GetMapping("/transcription-provider-type")
    public ResponseEntity<Map<String, String>> getTranscriptionProviderType(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) {
        return ResponseEntity.ok(Map.of("transcription_provider_type", "disabled"));
    }

    @PutMapping("/transcription-provider-type")
    public ResponseEntity<Map<String, String>> updateTranscriptionProviderType(
        @RequestBody Map<String, String> body,
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) {
        String transcription_provider_type = body.getOrDefault("transcription_provider_type", "disabled");
        return ResponseEntity.ok(Map.of("transcription_provider_type", transcription_provider_type));
    }

    // Audio mode
    @GetMapping("/audio-mode")
    public ResponseEntity<Map<String, String>> getAudioMode(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) {
        return ResponseEntity.ok(Map.of("audio_mode", "auto"));
    }

    @PutMapping("/audio-mode")
    public ResponseEntity<Map<String, String>> updateAudioMode(
        @RequestBody Map<String, String> body,
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) {
        String audio_mode = body.getOrDefault("audio_mode", "auto");
        return ResponseEntity.ok(Map.of("audio_mode", audio_mode));
    }

    // Local Whisper status
    @GetMapping("/local-whisper-status")
    public ResponseEntity<Map<String, Object>> getLocalWhisperStatus(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) {
        return ResponseEntity.ok(Map.of(
            "available", false,
            "ffmpeg_installed", false,
            "whisper_installed", false
        ));
    }

    // System prompt files
    @GetMapping("/system-prompt-files")
    public ResponseEntity<List<Map<String, String>>> listSystemPromptFiles(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) throws Exception {
        String effectiveAgentId = agentId != null ? agentId : "default";
        Path workspaceDir = PathUtils.getAgentWorkspace(effectiveAgentId);
        List<Map<String, String>> files = new ArrayList<>();

        String[] fileNames = {"PERSONA.md", "SYSTEM_PROMPT.md", "HEARTBEAT.md", "MEMORY.md"};
        for (String fileName : fileNames) {
            Path filePath = workspaceDir.resolve(fileName);
            if (Files.exists(filePath)) {
                files.add(Map.of(
                    "name", fileName,
                    "path", filePath.toString(),
                    "enabled", "true"
                ));
            }
        }

        return ResponseEntity.ok(files);
    }

    private Map<String, Object> loadAgentConfig(String agentId) {
        try {
            Path configPath = PathUtils.getAgentWorkspace(agentId).resolve("agent.json");
            if (!configPath.toFile().exists()) {
                return new HashMap<>();
            }
            return JsonUtils.read(configPath, Map.class);
        } catch (Exception e) {
            log.warn("Failed to load agent config for {}: {}", agentId, e.getMessage());
            return new HashMap<>();
        }
    }
}
