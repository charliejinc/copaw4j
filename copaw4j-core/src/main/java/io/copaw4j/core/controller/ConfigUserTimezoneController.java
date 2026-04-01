package io.copaw4j.core.controller;

import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;

/**
 * REST controller for user timezone configuration.
 */
@Slf4j
@RestController
@RequestMapping("/api/config")
public class ConfigUserTimezoneController {

    private static final Path TIMEZONE_FILE = PathUtils.getHomeDir().resolve("user-timezone.json");

    public record UserTimezoneConfig(String timezone, String abbreviation) {}

    private UserTimezoneConfig loadTimezone() {
        try {
            if (TIMEZONE_FILE.toFile().exists()) {
                return JsonUtils.read(TIMEZONE_FILE, UserTimezoneConfig.class);
            }
        } catch (Exception e) {
            log.warn("Failed to load timezone config", e);
        }
        return new UserTimezoneConfig("UTC", "UTC");
    }

    private void saveTimezone(UserTimezoneConfig config) {
        try {
            JsonUtils.write(TIMEZONE_FILE, config);
        } catch (Exception e) {
            log.error("Failed to save timezone config", e);
        }
    }

    @GetMapping("/user-timezone")
    public ResponseEntity<UserTimezoneConfig> getUserTimezone() {
        return ResponseEntity.ok(loadTimezone());
    }

    @PutMapping("/user-timezone")
    public ResponseEntity<UserTimezoneConfig> updateUserTimezone(@RequestBody UserTimezoneConfig body) {
        saveTimezone(body);
        return ResponseEntity.ok(body);
    }
}