package io.copaw4j.core.service;

import io.copaw4j.core.model.Config;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConfigServiceTest {
    @Test
    void testConfigDefaults() {
        Config config = new Config();
        assertEquals(1, config.getVersion());
        assertEquals("Asia/Shanghai", config.getUserTimezone());
    }

    @Test
    void testAgentsConfigDefaults() {
        Config.AgentsConfig agentsConfig = new Config.AgentsConfig();
        assertEquals("zh", agentsConfig.getLanguage());
        assertEquals("auto", agentsConfig.getAudioMode());
    }

    @Test
    void testAgentProfileRefDefaults() {
        Config.AgentProfileRef ref = new Config.AgentProfileRef();
        assertTrue(ref.isEnabled());
    }
}