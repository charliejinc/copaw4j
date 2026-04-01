package io.copaw4j.core.model;

import lombok.Data;

@Data
public class HeartbeatConfig {
    private int intervalMinutes = 60;
    private boolean enabled = true;
}
