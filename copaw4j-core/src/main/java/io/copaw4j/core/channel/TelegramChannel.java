package io.copaw4j.core.channel;

import io.copaw4j.core.model.TelegramConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Telegram channel implementation using Telegram Bot API.
 */
@Slf4j
@Component
public class TelegramChannel implements Channel {

    private final String name = "telegram";
    private TelegramConfig config;
    private ChannelCallback callback;
    private boolean running = false;
    private RestTemplate restTemplate;
    private String apiBaseUrl;

    public TelegramChannel() {
        this.restTemplate = new RestTemplate();
    }

    public void configure(TelegramConfig config) {
        this.config = config;
        if (config != null && config.getBotToken() != null && !config.getBotToken().isEmpty()) {
            this.apiBaseUrl = "https://api.telegram.org/bot" + config.getBotToken();
        }
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean isEnabled() {
        return config != null && config.isEnabled();
    }

    @Override
    public void start() throws Exception {
        if (!isEnabled()) {
            log.info("Telegram channel is disabled");
            return;
        }

        String botToken = config.getBotToken();
        if (botToken == null || botToken.isEmpty()) {
            log.warn("Telegram bot token not configured");
            return;
        }

        // Test the bot token by getting bot info
        try {
            String url = apiBaseUrl + "/getMe";
            @SuppressWarnings("unchecked")
            ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                if (Boolean.TRUE.equals(body.get("ok"))) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> result = (Map<String, Object>) body.get("result");
                    String botName = (String) result.get("username");
                    log.info("Telegram channel connected successfully as @{}", botName);
                    running = true;
                }
            }
        } catch (Exception e) {
            log.warn("Failed to verify Telegram bot token: {}. Bot will not be able to send/receive messages.", e.getMessage());
            // Still mark as running - we'll log when send is attempted
            running = true;
        }
    }

    @Override
    public void stop() throws Exception {
        running = false;
        log.info("Telegram channel stopped");
    }

    @Override
    public CompletableFuture<Void> sendText(String userId, String sessionId, String text) {
        return CompletableFuture.runAsync(() -> {
            if (!running || apiBaseUrl == null) {
                log.warn("Telegram channel not running, cannot send message");
                return;
            }

            try {
                // Send message using Telegram Bot API
                String url = apiBaseUrl + "/sendMessage";
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);

                Map<String, Object> body = Map.of(
                    "chat_id", userId,
                    "text", text,
                    "parse_mode", "Markdown"
                );

                HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
                @SuppressWarnings("unchecked")
                ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                    restTemplate.postForEntity(url, request, Map.class);

                if (response.getStatusCode().is2xxSuccessful()) {
                    log.debug("Telegram message sent to {}: {}", userId, text.substring(0, Math.min(50, text.length())));
                } else {
                    log.warn("Telegram send failed: {}", response.getStatusCode());
                }
            } catch (Exception e) {
                log.error("Failed to send Telegram message to {}: {}", userId, e.getMessage());
            }
        });
    }

    @Override
    public CompletableFuture<Void> sendMessage(String userId, String sessionId, Object message) {
        return sendText(userId, sessionId, message.toString());
    }

    @Override
    public void onMessage(ChannelMessage message, ChannelCallback callback) {
        this.callback = callback;
        log.info("Telegram message from {}: {}", message.getUserId(),
            message.getContent().substring(0, Math.min(50, message.getContent().length())));

        if (callback != null) {
            callback.onMessage(message);
        }
    }

    /**
     * Set webhook URL for receiving updates (used by the webhook controller).
     */
    public void setWebhook(String webhookUrl) {
        if (apiBaseUrl == null) {
            log.warn("Cannot set webhook - bot token not configured");
            return;
        }

        try {
            String url = apiBaseUrl + "/setWebhook";
            Map<String, Object> body = Map.of("url", webhookUrl);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body);
            @SuppressWarnings("unchecked")
            ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("Telegram webhook set to: {}", webhookUrl);
            } else {
                log.warn("Failed to set Telegram webhook: {}", response.getStatusCode());
            }
        } catch (Exception e) {
            log.error("Failed to set Telegram webhook: {}", e.getMessage());
        }
    }

    /**
     * Process an incoming Telegram update (called by webhook controller).
     */
    public void processUpdate(Map<String, Object> update) {
        if (update == null) return;

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> message = (Map<String, Object>) update.get("message");
            if (message == null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> editedMessage = (Map<String, Object>) update.get("edited_message");
                if (editedMessage != null) {
                    message = editedMessage;
                }
            }

            if (message == null) return;

            String chatId = String.valueOf(((Number) message.get("chat_id")).longValue());
            String text = (String) message.get("text");
            Integer messageId = (Integer) message.get("message_id");

            if (text != null && callback != null) {
                ChannelMessage channelMessage = new ChannelMessage();
                channelMessage.setChannelName("telegram");
                channelMessage.setUserId(chatId);
                channelMessage.setSessionId(null);
                channelMessage.setContent(text);
                channelMessage.setContentType("text");
                channelMessage.setRawMessage(message);
                channelMessage.setTimestamp(java.time.Instant.now());
                channelMessage.setMetadata(Map.of("message_id", messageId));
                callback.onMessage(channelMessage);
            }
        } catch (Exception e) {
            log.error("Failed to process Telegram update: {}", e.getMessage());
        }
    }
}