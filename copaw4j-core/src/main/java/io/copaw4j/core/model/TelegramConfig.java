package io.copaw4j.core.model;

import lombok.Data;

@Data
public class TelegramConfig {
    private String botToken;
    private String chatId;
    private boolean enabled;
}
