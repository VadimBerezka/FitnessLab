package com.fitness;

import com.fitness.config.ConfigLoader;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConfigLoaderTest {
    @Test void loadsDevConfiguration() {
        var config = ConfigLoader.load("config/dev.properties");
        assertEquals("dev", config.environment());
        assertEquals(2, config.maxParticipants());
        assertEquals(30, config.durationMinutes());
        assertEquals(1, config.maxActiveBookingsPerClient());
    }
    @Test void loadsTestConfiguration() {
        var config = ConfigLoader.load("config/test.properties");
        assertEquals("test", config.environment());
        assertEquals(3, config.maxParticipants());
        assertEquals(45, config.durationMinutes());
        assertEquals(2, config.maxActiveBookingsPerClient());
    }
    @Test void rejectsInvalidConfiguration() {
        var error = assertThrows(IllegalArgumentException.class, () -> ConfigLoader.load("config/invalid.properties"));
        assertTrue(error.getMessage().contains("greater than zero"));
    }
}
