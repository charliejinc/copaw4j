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
@RequestMapping("/api/settings")
public class SettingsController {

    private static final Set<String> VALID_LANGUAGES = Set.of("en", "zh", "ja", "ru");
    private static final Path SETTINGS_FILE;

    static {
        // Initialize in static block to catch exceptions early
        Path homeDir;
        try {
            homeDir = PathUtils.getHomeDir();
        } catch (Exception e) {
            homeDir = Path.of(System.getProperty("user.home"));
        }
        SETTINGS_FILE = homeDir.resolve("settings.json");
    }

    private Map<String, Object> loadSettings() {
        try {
            if (!SETTINGS_FILE.toFile().exists()) {
                return new HashMap<>();
            }
            return JsonUtils.read(SETTINGS_FILE, Map.class);
        } catch (Exception e) {
            log.warn("Failed to load settings, using defaults: {}", e.getMessage());
            return new HashMap<>();
        }
    }

    private void saveSettings(Map<String, Object> data) {
        try {
            JsonUtils.write(SETTINGS_FILE, data);
        } catch (Exception e) {
            log.error("Failed to save settings", e);
        }
    }

    @GetMapping("/language")
    public ResponseEntity<Map<String, String>> getLanguage() {
        Map<String, Object> settings = loadSettings();
        String language = (String) settings.getOrDefault("language", "en");
        return ResponseEntity.ok(Map.of("language", language));
    }

    @PutMapping("/language")
    public ResponseEntity<?> putLanguage(@RequestBody Map<String, String> body) {
        String language = body.getOrDefault("language", "").trim();
        if (!VALID_LANGUAGES.contains(language)) {
            return ResponseEntity.badRequest().body(Map.of(
                "detail", "Invalid language, must be one of " + VALID_LANGUAGES
            ));
        }
        Map<String, Object> settings = loadSettings();
        settings.put("language", language);
        saveSettings(settings);
        return ResponseEntity.ok(Map.of("language", language));
    }
}
