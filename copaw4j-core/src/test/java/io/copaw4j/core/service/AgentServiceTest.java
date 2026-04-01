package io.copaw4j.core.service;

import io.copaw4j.core.util.IdGenerator;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AgentServiceTest {
    @Test
    void testIdGeneration() {
        String id1 = IdGenerator.generateShortId();
        String id2 = IdGenerator.generateShortId();

        assertNotNull(id1);
        assertNotNull(id2);
        assertEquals(6, id1.length());
        assertEquals(6, id2.length());
        // IDs should be different (very high probability)
        assertNotEquals(id1, id2);
    }

    @Test
    void testIdIsAlphanumeric() {
        String id = IdGenerator.generateShortId();
        assertTrue(id.matches("[a-z0-9]+"), "ID should be alphanumeric lowercase");
    }
}