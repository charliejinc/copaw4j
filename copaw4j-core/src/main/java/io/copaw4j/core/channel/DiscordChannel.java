package io.copaw4j.core.channel;

import io.copaw4j.core.model.DiscordConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Discord channel implementation using Discord Bot API.
 */
@Slf4j
@Component
public class DiscordChannel implements Channel {

    private final String name = "discord";
    private DiscordConfig config;
    private ChannelCallback callback;
    private boolean running = false;
    private RestTemplate restTemplate;
    private String apiBaseUrl;

    public DiscordChannel() {
        this.restTemplate = new RestTemplate();
    }

    public void configure(DiscordConfig config) {
        this.config = config;
        if (config != null && config.getBotToken() != null && !config.getBotToken().isEmpty()) {
            this.apiBaseUrl = "https://discord.com/api/v10";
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
            log.info("Discord channel is disabled");
            return;
        }

        String botToken = config.getBotToken();
        if (botToken == null || botToken.isEmpty()) {
            log.warn("Discord bot token not configured");
            return;
        }

        // Test the bot token by getting current user
        try {
            String url = apiBaseUrl + "/users/@me";
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(botToken);

            @SuppressWarnings("unchecked")
            ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                String botName = (String) response.getBody().get("username");
                log.info("Discord channel connected successfully as {}", botName);
                running = true;
            }
        } catch (Exception e) {
            log.warn("Failed to verify Discord bot token: {}. Bot will not be able to send/receive messages.", e.getMessage());
            running = true;
        }
    }

    @Override
    public void stop() throws Exception {
        running = false;
        log.info("Discord channel stopped");
    }

    @Override
    public CompletableFuture<Void> sendText(String userId, String sessionId, String text) {
        return CompletableFuture.runAsync(() -> {
            if (!running || apiBaseUrl == null) {
                log.warn("Discord channel not running, cannot send message");
                return;
            }

            try {
                String url = apiBaseUrl + "/channels/" + userId + "/messages";
                HttpHeaders headers = new HttpHeaders();
                headers.setBearerAuth(config.getBotToken());
                headers.setContentType(MediaType.APPLICATION_JSON);

                Map<String, Object> body = Map.of("content", text);
                HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

                @SuppressWarnings("unchecked")
                ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                    restTemplate.postForEntity(url, request, Map.class);

                if (response.getStatusCode().is2xxSuccessful()) {
                    log.debug("Discord message sent to {}: {}", userId, text.substring(0, Math.min(50, text.length())));
                } else {
                    log.warn("Discord send failed: {}", response.getStatusCode());
                }
            } catch (Exception e) {
                log.error("Failed to send Discord message to {}: {}", userId, e.getMessage());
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
        log.info("Discord message from {}: {}", message.getUserId(),
            message.getContent().substring(0, Math.min(50, message.getContent().length())));

        if (callback != null) {
            callback.onMessage(message);
        }
    }

    /**
     * Process an incoming Discord webhook/GCF event (called by webhook controller).
     */
    public void processWebhookEvent(Map<String, Object> event) {
        if (event == null) return;

        try {
            String eventType = (String) event.get("type");
            if (eventType == null) return;

            // Message create event
            if ("MESSAGE_CREATE".equals(eventType) || "MESSAGE".equals(eventType)) {
                @SuppressWarnings("unchecked")
                Map<String, Object> d = (Map<String, Object>) event.get("d");
                if (d == null) d = event;

                String channelId = (String) d.get("channel_id");
                String content = (String) d.get("content");
                String authorId = null;

                @SuppressWarnings("unchecked")
                Map<String, Object> author = (Map<String, Object>) d.get("author");
                if (author != null) {
                    authorId = (String) author.get("id");
                }

                if (content != null && !content.isEmpty() && authorId != null && callback != null) {
                    ChannelMessage channelMessage = new ChannelMessage();
                    channelMessage.setChannelName("discord");
                    channelMessage.setUserId(authorId);
                    channelMessage.setSessionId(channelId);
                    channelMessage.setContent(content);
                    channelMessage.setContentType("text");
                    channelMessage.setRawMessage(d);
                    channelMessage.setTimestamp(java.time.Instant.now());
                    callback.onMessage(channelMessage);
                }
            }
        } catch (Exception e) {
            log.error("Failed to process Discord event: {}", e.getMessage());
        }
    }
}