package io.copaw4j.core.model;

import lombok.Data;

@Data
public class DiscordConfig {
    private String botToken;
    private String channelId;
    private boolean enabled;
}
