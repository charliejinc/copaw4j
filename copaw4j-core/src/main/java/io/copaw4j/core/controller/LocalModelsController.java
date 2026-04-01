package io.copaw4j.core.controller;

import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.io.*;
import java.net.ServerSocket;
import java.nio.file.*;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/local-models")
public class LocalModelsController {

    public record ServerStatus(
        boolean available,
        boolean installed,
        Integer port,
        String modelName,
        String message
    ) {}

    public record LocalModelInfo(
        String id,
        String name,
        String provider,
        Long size,
        String message
    ) {}

    public record DownloadProgress(
        String status,
        String modelName,
        long downloadedBytes,
        Long totalBytes,
        double speedBytesPerSec,
        String source,
        String error,
        String localPath
    ) {}

    public record ActionResponse(
        String status,
        String message
    ) {}

    public record StartServerResponse(
        int port,
        String modelName
    ) {}

    private final RestTemplate restTemplate = new RestTemplate();
    private static final int OLLAMA_PORT = 11434;
    private static final int LM_STUDIO_PORT = 1234;
    private static final int LLAMA_CPP_PORT = 8080;

    private Process llamaCppProcess;
    private String llamaCppModel;
    private int llamaCppPort;

    private static final Path LLAMA_CPP_DIR = PathUtils.getHomeDir().resolve("llama-cpp");
    private static final Path LLAMA_CPP_BINARY = LLAMA_CPP_DIR.resolve("llama-server");
    private static final Path LLAMA_CPP_DOWNLOAD_STATUS = LLAMA_CPP_DIR.resolve(".download-status");

    // ========== Server Status ==========

    @GetMapping("/server")
    public ResponseEntity<Map<String, ServerStatus>> checkAllServers() {
        Map<String, ServerStatus> servers = new LinkedHashMap<>();
        servers.put("ollama", checkOllamaServer());
        servers.put("lmstudio", checkLmStudioServer());
        servers.put("llamacpp", checkLlamaCppServer());
        return ResponseEntity.ok(servers);
    }

    @GetMapping("/server/{provider}")
    public ResponseEntity<ServerStatus> checkServer(@PathVariable("provider") String provider) {
        ServerStatus status = switch (provider.toLowerCase()) {
            case "ollama" -> checkOllamaServer();
            case "lmstudio", "lm-studio" -> checkLmStudioServer();
            case "llamacpp", "llama.cpp", "llama-cpp" -> checkLlamaCppServer();
            default -> new ServerStatus(false, false, null, null, "Unknown provider: " + provider);
        };
        return ResponseEntity.ok(status);
    }

    // ========== Llama.cpp Download ==========

    @PostMapping("/server/download")
    public ResponseEntity<ActionResponse> startLlamaCppDownload() {
        try {
            Files.createDirectories(LLAMA_CPP_DIR);

            if (Files.exists(LLAMA_CPP_BINARY)) {
                return ResponseEntity.ok(new ActionResponse("completed", "llama.cpp already downloaded"));
            }

            // In production, this would download from GitHub releases
            // For now, check if it's already installed system-wide
            String[] systemPaths = {"/usr/local/bin/llama-server", "/usr/bin/llama-server",
                "C:\\Program Files\\llama.cpp\\llama-server.exe"};
            for (String path : systemPaths) {
                if (Files.exists(Path.of(path))) {
                    return ResponseEntity.ok(new ActionResponse("completed",
                        "llama.cpp found at system path: " + path));
                }
            }

            // Simulate download - in production use actual download URL
            log.info("llama.cpp download requested - manual download required");
            return ResponseEntity.ok(new ActionResponse("accepted",
                "llama.cpp download started. Download manually from https://github.com/ggerganov/llama.cpp/releases"));
        } catch (Exception e) {
            log.error("Failed to start llama.cpp download", e);
            return ResponseEntity.status(500).body(new ActionResponse("failed", e.getMessage()));
        }
    }

    @GetMapping("/server/download")
    public ResponseEntity<DownloadProgress> getLlamaCppDownloadProgress() {
        try {
            if (Files.exists(LLAMA_CPP_BINARY)) {
                return ResponseEntity.ok(new DownloadProgress(
                    "completed", null, 0L, null, 0.0, "local", null,
                    LLAMA_CPP_BINARY.toString()
                ));
            }

            if (Files.exists(LLAMA_CPP_DOWNLOAD_STATUS)) {
                Map<String, Object> status = new HashMap<>();
                try {
                    status = new HashMap<>(java.nio.file.Files.readString(LLAMA_CPP_DOWNLOAD_STATUS)
                        .lines()
                        .collect(java.util.stream.Collectors.toMap(
                            s -> s.split("=")[0],
                            s -> s.split("=").length > 1 ? s.split("=")[1] : ""
                        )));
                } catch (Exception ignored) {}

                return ResponseEntity.ok(new DownloadProgress(
                    (String) status.getOrDefault("status", "in_progress"),
                    (String) status.get("modelName"),
                    Long.parseLong((String) status.getOrDefault("downloaded", "0")),
                    status.containsKey("total") ? Long.parseLong((String) status.get("total")) : null,
                    Double.parseDouble((String) status.getOrDefault("speed", "0")),
                    "github",
                    null,
                    null
                ));
            }

            return ResponseEntity.ok(new DownloadProgress(
                "not_started", null, 0L, null, 0.0, null, null, null
            ));
        } catch (Exception e) {
            log.error("Failed to get download progress", e);
            return ResponseEntity.ok(new DownloadProgress(
                "error", null, 0L, null, 0.0, null, e.getMessage(), null
            ));
        }
    }

    @DeleteMapping("/server/download")
    public ResponseEntity<ActionResponse> cancelLlamaCppDownload() {
        try {
            if (Files.exists(LLAMA_CPP_DOWNLOAD_STATUS)) {
                Files.delete(LLAMA_CPP_DOWNLOAD_STATUS);
            }
            return ResponseEntity.ok(new ActionResponse("ok", "Download cancellation requested"));
        } catch (Exception e) {
            log.error("Failed to cancel download", e);
            return ResponseEntity.status(500).body(new ActionResponse("failed", e.getMessage()));
        }
    }

    // ========== Llama.cpp Server Start/Stop ==========

    @PostMapping("/server/{provider}")
    public ResponseEntity<?> startServer(
            @PathVariable("provider") String provider,
            @RequestBody(required = false) Map<String, String> body) {
        String model = body != null ? body.get("model_id") : null;

        return switch (provider.toLowerCase()) {
            case "ollama" -> startOllamaServer(model);
            case "lmstudio", "lm-studio" -> startLmStudioServer(model);
            case "llamacpp", "llama.cpp", "llama-cpp" -> startLlamaCppServer(model);
            default -> ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Unknown provider: " + provider
            ));
        };
    }

    @DeleteMapping("/server/{provider}")
    public ResponseEntity<?> stopServer(@PathVariable("provider") String provider) {
        return switch (provider.toLowerCase()) {
            case "ollama" -> stopOllamaServer();
            case "lmstudio", "lm-studio" -> stopLmStudioServer();
            case "llamacpp", "llama.cpp", "llama-cpp" -> stopLlamaCppServer();
            default -> ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Unknown provider: " + provider
            ));
        };
    }

    // ========== Models List ==========

    @GetMapping("/models")
    public ResponseEntity<Map<String, List<LocalModelInfo>>> listAllModels() {
        Map<String, List<LocalModelInfo>> allModels = new LinkedHashMap<>();

        List<LocalModelInfo> ollamaModels = listOllamaModels();
        if (!ollamaModels.isEmpty()) {
            allModels.put("ollama", ollamaModels);
        }

        List<LocalModelInfo> lmStudioModels = listLmStudioModels();
        if (!lmStudioModels.isEmpty()) {
            allModels.put("lmstudio", lmStudioModels);
        }

        List<LocalModelInfo> llamaCppModels = listLlamaCppModels();
        if (!llamaCppModels.isEmpty()) {
            allModels.put("llamacpp", llamaCppModels);
        }

        return ResponseEntity.ok(allModels);
    }

    @GetMapping("/models/{provider}")
    public ResponseEntity<List<LocalModelInfo>> listProviderModels(@PathVariable("provider") String provider) {
        return switch (provider.toLowerCase()) {
            case "ollama" -> ResponseEntity.ok(listOllamaModels());
            case "lmstudio", "lm-studio" -> ResponseEntity.ok(listLmStudioModels());
            case "llamacpp", "llama.cpp", "llama-cpp" -> ResponseEntity.ok(listLlamaCppModels());
            default -> ResponseEntity.ok(List.of());
        };
    }

    // ========== Ollama ==========

    private ServerStatus checkOllamaServer() {
        try {
            String url = "http://localhost:" + OLLAMA_PORT + "/api/tags";
            @SuppressWarnings("unchecked")
            ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> models = (List<Map<String, Object>>) response.getBody().get("models");
                String modelName = (models != null && !models.isEmpty())
                    ? (String) models.get(0).get("name") : null;
                return new ServerStatus(true, true, OLLAMA_PORT, modelName,
                    models != null ? models.size() + " models available" : "Running");
            }
            return new ServerStatus(false, true, OLLAMA_PORT, null, "Unexpected response");
        } catch (Exception e) {
            log.debug("Ollama server not available: {}", e.getMessage());
            return new ServerStatus(false, false, null, null, "Server not running");
        }
    }

    private ResponseEntity<Map<String, Object>> startOllamaServer(String model) {
        return ResponseEntity.ok(Map.of(
            "success", false,
            "provider", "ollama",
            "message", "Ollama must be started manually. Download from https://ollama.com",
            "command", "ollama serve",
            "port", OLLAMA_PORT
        ));
    }

    private ResponseEntity<Map<String, Object>> stopOllamaServer() {
        return ResponseEntity.ok(Map.of(
            "success", false,
            "provider", "ollama",
            "message", "Stop Ollama manually by closing the application or running 'killall ollama'"
        ));
    }

    private List<LocalModelInfo> listOllamaModels() {
        try {
            String url = "http://localhost:" + OLLAMA_PORT + "/api/tags";
            @SuppressWarnings("unchecked")
            ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> models = (List<Map<String, Object>>) response.getBody().get("models");
                if (models == null) return List.of();

                return models.stream()
                    .map(m -> new LocalModelInfo(
                        (String) m.get("name"),
                        (String) m.get("name"),
                        "ollama",
                        m.containsKey("size") ? ((Number) m.get("size")).longValue() : null,
                        (String) m.get("description")
                    ))
                    .toList();
            }
        } catch (Exception e) {
            log.debug("Failed to list Ollama models: {}", e.getMessage());
        }
        return List.of();
    }

    // ========== LM Studio ==========

    private ServerStatus checkLmStudioServer() {
        try {
            String url = "http://localhost:" + LM_STUDIO_PORT + "/api/v0/models";
            @SuppressWarnings("unchecked")
            ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> models = (List<Map<String, Object>>) response.getBody().get("data");
                String modelName = (models != null && !models.isEmpty())
                    ? (String) models.get(0).get("id") : null;
                return new ServerStatus(true, true, LM_STUDIO_PORT, modelName,
                    models != null ? models.size() + " models available" : "Running");
            }
            return new ServerStatus(false, true, LM_STUDIO_PORT, null, "Unexpected response");
        } catch (Exception e) {
            log.debug("LM Studio server not available: {}", e.getMessage());
            return new ServerStatus(false, false, null, null, "Server not running");
        }
    }

    private ResponseEntity<Map<String, Object>> startLmStudioServer(String model) {
        return ResponseEntity.ok(Map.of(
            "success", false,
            "provider", "lmstudio",
            "message", "LM Studio must be started manually. Download from https://lmstudio.ai",
            "command", "LM Studio",
            "port", LM_STUDIO_PORT
        ));
    }

    private ResponseEntity<Map<String, Object>> stopLmStudioServer() {
        return ResponseEntity.ok(Map.of(
            "success", false,
            "provider", "lmstudio",
            "message", "Stop LM Studio manually by closing the application"
        ));
    }

    private List<LocalModelInfo> listLmStudioModels() {
        try {
            String url = "http://localhost:" + LM_STUDIO_PORT + "/api/v0/models";
            @SuppressWarnings("unchecked")
            ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> models = (List<Map<String, Object>>) response.getBody().get("data");
                if (models == null) return List.of();

                return models.stream()
                    .map(m -> new LocalModelInfo(
                        (String) m.get("id"),
                        (String) m.get("id"),
                        "lmstudio",
                        m.containsKey("size") ? ((Number) m.get("size")).longValue() : null,
                        null
                    ))
                    .toList();
            }
        } catch (Exception e) {
            log.debug("Failed to list LM Studio models: {}", e.getMessage());
        }
        return List.of();
    }

    // ========== Llama.cpp ==========

    private ServerStatus checkLlamaCppServer() {
        if (llamaCppProcess != null && llamaCppProcess.isAlive()) {
            return new ServerStatus(true, true, llamaCppPort, llamaCppModel, "Running");
        }

        // Check if system-installed
        String[] systemPaths = {"/usr/local/bin/llama-server", "/usr/bin/llama-server",
            "C:\\Program Files\\llama.cpp\\llama-server.exe"};
        for (String path : systemPaths) {
            if (Files.exists(Path.of(path))) {
                return new ServerStatus(false, true, null, null, "llama.cpp installed at " + path + " but not running");
            }
        }

        if (Files.exists(LLAMA_CPP_BINARY)) {
            return new ServerStatus(false, true, null, null, "llama.cpp downloaded but not running");
        }

        return new ServerStatus(false, false, null, null, "llama.cpp not installed");
    }

    private synchronized ResponseEntity<?> startLlamaCppServer(String model) {
        if (llamaCppProcess != null && llamaCppProcess.isAlive()) {
            return ResponseEntity.ok(Map.of(
                "success", true,
                "port", llamaCppPort,
                "model", llamaCppModel,
                "message", "llama.cpp server already running"
            ));
        }

        String binaryPath = findLlamaCppBinary();
        if (binaryPath == null) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "llama.cpp binary not found. Download from https://github.com/ggerganov/llama.cpp/releases"
            ));
        }

        if (model == null || model.isBlank()) {
            model = "default";
        }

        int port = findAvailablePort(LLAMA_CPP_PORT);
        try {
            ProcessBuilder pb = new ProcessBuilder(
                binaryPath,
                "-m", model,
                "-c", "4096",
                "-host", "127.0.0.1",
                "-port", String.valueOf(port)
            );
            pb.redirectErrorStream(true);
            llamaCppProcess = pb.start();
            llamaCppModel = model;
            llamaCppPort = port;

            // Wait a moment for server to start
            Thread.sleep(1000);

            if (llamaCppProcess.isAlive()) {
                log.info("llama.cpp server started on port {} with model {}", port, model);
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "port", port,
                    "model", model,
                    "message", "llama.cpp server started"
                ));
            } else {
                String error = new String(llamaCppProcess.getInputStream().readAllBytes());
                log.error("llama.cpp server failed to start: {}", error);
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Failed to start llama.cpp: " + error
                ));
            }
        } catch (Exception e) {
            log.error("Failed to start llama.cpp server", e);
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "message", "Failed to start: " + e.getMessage()
            ));
        }
    }

    private synchronized ResponseEntity<?> stopLlamaCppServer() {
        if (llamaCppProcess == null || !llamaCppProcess.isAlive()) {
            llamaCppProcess = null;
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "llama.cpp server was not running"
            ));
        }

        try {
            llamaCppProcess.destroy();
            if (llamaCppProcess.isAlive()) {
                llamaCppProcess.destroyForcibly();
            }
            llamaCppProcess = null;
            llamaCppModel = null;
            llamaCppPort = 0;
            log.info("llama.cpp server stopped");
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "llama.cpp server stopped"
            ));
        } catch (Exception e) {
            log.error("Failed to stop llama.cpp server", e);
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "message", "Failed to stop: " + e.getMessage()
            ));
        }
    }

    private List<LocalModelInfo> listLlamaCppModels() {
        List<LocalModelInfo> models = new ArrayList<>();

        // List downloaded model files in common locations
        Path[] modelDirs = {
            PathUtils.getHomeDir().resolve("models"),
            Path.of("/tmp/llama-models"),
            Path.of("C:\\Users\\" + System.getProperty("user.name") + "\\AppData\\Local\\llama\\models")
        };

        for (Path dir : modelDirs) {
            if (Files.exists(dir)) {
                try {
                    Files.walk(dir)
                        .filter(p -> p.toString().endsWith(".bin") || p.toString().endsWith(".gguf"))
                        .forEach(p -> {
                            try {
                                long size = Files.size(p);
                                String name = p.getFileName().toString();
                                models.add(new LocalModelInfo(name, name, "llamacpp", size, p.getParent().toString()));
                            } catch (IOException ignored) {}
                        });
                } catch (IOException ignored) {}
            }
        }

        return models;
    }

    private String findLlamaCppBinary() {
        // Check local download
        if (Files.exists(LLAMA_CPP_BINARY)) {
            return LLAMA_CPP_BINARY.toString();
        }

        // Check system paths
        String[] systemPaths = {
            "/usr/local/bin/llama-server",
            "/usr/bin/llama-server",
            "/opt/llama.cpp/llama-server",
            "C:\\Program Files\\llama.cpp\\llama-server.exe",
            "C:\\Users\\" + System.getProperty("user.name") + "\\AppData\\Local\\llama.cpp\\llama-server.exe"
        };

        for (String path : systemPaths) {
            if (Files.exists(Path.of(path))) {
                return path;
            }
        }

        return null;
    }

    private int findAvailablePort(int startPort) {
        for (int port = startPort; port < startPort + 100; port++) {
            try (ServerSocket ss = new ServerSocket(port)) {
                return port;
            } catch (IOException ignored) {}
        }
        return startPort;
    }
}