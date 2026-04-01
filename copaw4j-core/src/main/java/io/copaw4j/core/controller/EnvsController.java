package io.copaw4j.core.controller;

import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/envs")
public class EnvsController {

    private static final Path ENVS_FILE = PathUtils.getHomeDir().resolve("envs.json");

    private Map<String, String> loadEnvs() {
        try {
            Map<String, String> result = JsonUtils.read(ENVS_FILE, Map.class);
            return result != null ? result : new HashMap<>();
        } catch (Exception e) {
            log.warn("Failed to load envs file, returning empty map", e);
            return new HashMap<>();
        }
    }

    private void saveEnvs(Map<String, String> envs) {
        try {
            JsonUtils.write(ENVS_FILE, envs);
        } catch (IOException e) {
            log.error("Failed to save envs", e);
        }
    }

    public record EnvVar(String key, String value) {}

    @GetMapping
    public ResponseEntity<List<EnvVar>> listEnvs() {
        Map<String, String> envs = loadEnvs();
        List<EnvVar> result = new ArrayList<>();
        envs.forEach((k, v) -> result.add(new EnvVar(k, v)));
        return ResponseEntity.ok(result);
    }

    @PutMapping
    public ResponseEntity<List<EnvVar>> batchSaveEnvs(@RequestBody Map<String, String> body) {
        for (String key : body.keySet()) {
            if (key.trim().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
        }
        Map<String, String> cleaned = new TreeMap<>();
        body.forEach((k, v) -> cleaned.put(k.trim(), v));
        saveEnvs(cleaned);
        List<EnvVar> result = new ArrayList<>();
        cleaned.forEach((k, v) -> result.add(new EnvVar(k, v)));
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{key}")
    public ResponseEntity<List<EnvVar>> deleteEnv(@PathVariable("key") String key) {
        Map<String, String> envs = loadEnvs();
        if (!envs.containsKey(key)) {
            return ResponseEntity.notFound().build();
        }
        envs.remove(key);
        saveEnvs(envs);
        List<EnvVar> result = new ArrayList<>();
        envs.forEach((k, v) -> result.add(new EnvVar(k, v)));
        return ResponseEntity.ok(result);
    }
}
