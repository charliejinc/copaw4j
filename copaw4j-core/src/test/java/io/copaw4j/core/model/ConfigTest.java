package io.copaw4j.core.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {
    @Test
    void testCreateConfig() {
        Config config = new Config();
        assertEquals(1, config.getVersion());
    }

    @Test
    void testAgentsConfigDefaults() {
        Config.AgentsConfig agents = new Config.AgentsConfig();
        assertEquals("zh", agents.getLanguage());
    }
}