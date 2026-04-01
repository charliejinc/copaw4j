package io.copaw4j.core.channel;

import io.copaw4j.core.model.FeishuConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Feishu (飞书) channel implementation using Feishu Open API.
 */
@Slf4j
@Component
public class FeishuChannel implements Channel {

    private final String name = "feishu";
    private FeishuConfig config;
    private ChannelCallback callback;
    private boolean running = false;
    private RestTemplate restTemplate;
    private String tenantAccessToken;
    private String apiBaseUrl = "https://open.feishu.cn/open-apis";

    public FeishuChannel() {
        this.restTemplate = new RestTemplate();
    }

    public void configure(FeishuConfig config) {
        this.config = config;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean isEnabled() {
        return config != null && config.isEnabled();
    }

    private String getTenantAccessToken() {
        if (tenantAccessToken != null) {
            return tenantAccessToken;
        }

        String appId = config.getAppId();
        String appSecret = config.getAppSecret();
        if (appId == null || appSecret == null) {
            return null;
        }

        try {
            String url = apiBaseUrl + "/auth/v3/tenant_access_token/internal";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = Map.of(
                "app_id", appId,
                "app_secret", appSecret
            );
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            @SuppressWarnings("unchecked")
            ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                tenantAccessToken = (String) response.getBody().get("tenant_access_token");
                return tenantAccessToken;
            }
        } catch (Exception e) {
            log.error("Failed to get Feishu tenant access token: {}", e.getMessage());
        }
        return null;
    }

    @Override
    public void start() throws Exception {
        if (!isEnabled()) {
            log.info("Feishu channel is disabled");
            return;
        }

        String appId = config.getAppId();
        if (appId == null || appId.isEmpty()) {
            log.warn("Feishu app id not configured");
            return;
        }

        // Verify credentials by getting access token
        String token = getTenantAccessToken();
        if (token != null) {
            log.info("Feishu channel connected successfully");
            running = true;
        } else {
            log.warn("Failed to verify Feishu credentials");
            running = true; // Still mark as running to allow config attempts
        }
    }

    @Override
    public void stop() throws Exception {
        running = false;
        tenantAccessToken = null;
        log.info("Feishu channel stopped");
    }

    @Override
    public CompletableFuture<Void> sendText(String userId, String sessionId, String text) {
        return CompletableFuture.runAsync(() -> {
            if (!running) {
                log.warn("Feishu channel not running, cannot send message");
                return;
            }

            String token = getTenantAccessToken();
            if (token == null) {
                log.warn("Feishu access token not available");
                return;
            }

            try {
                String url = apiBaseUrl + "/im/v1/messages?receive_id_type=open_id";
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.set("Authorization", "Bearer " + token);

                Map<String, Object> body = Map.of(
                    "receive_id", userId,
                    "msg_type", "text",
                    "content", Map.of("text", text)
                );
                HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

                @SuppressWarnings("unchecked")
                ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                    restTemplate.postForEntity(url, request, Map.class);

                if (response.getStatusCode().is2xxSuccessful()) {
                    log.debug("Feishu message sent to {}: {}", userId, text.substring(0, Math.min(50, text.length())));
                } else {
                    log.warn("Feishu send failed: {}", response.getStatusCode());
                }
            } catch (Exception e) {
                log.error("Failed to send Feishu message to {}: {}", userId, e.getMessage());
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
        log.info("Feishu message from {}: {}", message.getUserId(),
            message.getContent().substring(0, Math.min(50, message.getContent().length())));

        if (callback != null) {
            callback.onMessage(message);
        }
    }

    /**
     * Process an incoming Feishu event (called by webhook controller).
     */
    @SuppressWarnings("unchecked")
    public void processEvent(Map<String, Object> event) {
        if (event == null) return;

        try {
            String eventType = (String) event.get("type");
            if (eventType == null) {
                eventType = (String) event.get("event_type");
            }

            if ("im.message.receive_v1".equals(eventType) || "message".equals(eventType)) {
                Map<String, Object> messageData = (Map<String, Object>) event.get("message");
                if (messageData == null) messageData = event;

                String messageId = (String) messageData.get("message_id");
                Map<String, Object> body = (Map<String, Object>) messageData.get("body");
                String content = body != null ? (String) body.get("content") : null;
                Map<String, Object> sender = (Map<String, Object>) messageData.get("sender");
                String senderId = sender != null ? (String) sender.get("id") : null;
                String chatId = (String) messageData.get("chat_id");

                if (content != null && callback != null) {
                    ChannelMessage channelMessage = new ChannelMessage();
                    channelMessage.setChannelName("feishu");
                    channelMessage.setUserId(senderId);
                    channelMessage.setSessionId(chatId);
                    channelMessage.setContent(content);
                    channelMessage.setContentType("text");
                    channelMessage.setRawMessage(messageData);
                    channelMessage.setTimestamp(java.time.Instant.now());
                    channelMessage.setMetadata(Map.of("message_id", messageId));
                    callback.onMessage(channelMessage);
                }
            }
        } catch (Exception e) {
            log.error("Failed to process Feishu event: {}", e.getMessage());
        }
    }
}