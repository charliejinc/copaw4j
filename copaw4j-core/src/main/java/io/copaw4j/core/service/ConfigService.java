package io.copaw4j.core.service;

import io.copaw4j.core.model.Config;
import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.nio.file.Path;

@Slf4j
@Service
public class ConfigService {

    private Config config;

    @PostConstruct
    public void init() {
        load();
    }

    public Config load() {
        Path configPath = PathUtils.getConfigDir().resolve("config.json");
        try {
            config = JsonUtils.read(configPath, Config.class);
            if (config == null) {
                config = new Config();
                save();
            }
        } catch (Exception e) {
            log.warn("Failed to load config, using default: {}", e.getMessage());
            config = new Config();
        }
        return config;
    }

    public void save() {
        Path configPath = PathUtils.getConfigDir().resolve("config.json");
        try {
            JsonUtils.write(configPath, config);
        } catch (Exception e) {
            log.error("Failed to save config: {}", e.getMessage());
        }
    }

    public Config getConfig() {
        return config;
    }
}
