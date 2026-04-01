package io.copaw4j.core.channel;

import io.copaw4j.core.model.DingTalkConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * DingTalk (钉钉) channel implementation using DingTalk Server API.
 */
@Slf4j
@Component
public class DingTalkChannel implements Channel {

    private final String name = "dingtalk";
    private DingTalkConfig config;
    private ChannelCallback callback;
    private boolean running = false;
    private RestTemplate restTemplate;
    private String accessToken;
    private String apiBaseUrl = "https://api.dingtalk.com/v1.0";

    public DingTalkChannel() {
        this.restTemplate = new RestTemplate();
    }

    public void configure(DingTalkConfig config) {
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

    private String getAccessToken() {
        if (accessToken != null) {
            return accessToken;
        }

        String appKey = config.getAppKey();
        String appSecret = config.getAppSecret();
        if (appKey == null || appSecret == null) {
            return null;
        }

        try {
            String url = apiBaseUrl + "/oauth2/accessToken";
            Map<String, Object> body = Map.of(
                "appKey", appKey,
                "appSecret", appSecret
            );
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body);
            @SuppressWarnings("unchecked")
            ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                accessToken = (String) response.getBody().get("accessToken");
                return accessToken;
            }
        } catch (Exception e) {
            log.error("Failed to get DingTalk access token: {}", e.getMessage());
        }
        return null;
    }

    @Override
    public void start() throws Exception {
        if (!isEnabled()) {
            log.info("DingTalk channel is disabled");
            return;
        }

        String appKey = config.getAppKey();
        if (appKey == null || appKey.isEmpty()) {
            log.warn("DingTalk app key not configured");
            return;
        }

        // Verify credentials by getting access token
        String token = getAccessToken();
        if (token != null) {
            log.info("DingTalk channel connected successfully");
            running = true;
        } else {
            log.warn("Failed to verify DingTalk credentials");
            running = true; // Still mark as running to allow config attempts
        }
    }

    @Override
    public void stop() throws Exception {
        running = false;
        accessToken = null;
        log.info("DingTalk channel stopped");
    }

    @Override
    public CompletableFuture<Void> sendText(String userId, String sessionId, String text) {
        return CompletableFuture.runAsync(() -> {
            if (!running) {
                log.warn("DingTalk channel not running, cannot send message");
                return;
            }

            String token = getAccessToken();
            if (token == null) {
                log.warn("DingTalk access token not available");
                return;
            }

            try {
                String url = apiBaseUrl + "/im/v1/messages";
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.set("x-acs-dingtalk-access-token", token);

                Map<String, Object> body = Map.of(
                    "robotCode", config.getAppKey(),
                    "userId", userId,
                    "msg", Map.of(
                        "msgtype", "text",
                        "text", Map.of("content", text)
                    )
                );
                HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

                @SuppressWarnings("unchecked")
                ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                    restTemplate.postForEntity(url, request, Map.class);

                if (response.getStatusCode().is2xxSuccessful()) {
                    log.debug("DingTalk message sent to {}: {}", userId, text.substring(0, Math.min(50, text.length())));
                } else {
                    log.warn("DingTalk send failed: {}", response.getStatusCode());
                }
            } catch (Exception e) {
                log.error("Failed to send DingTalk message to {}: {}", userId, e.getMessage());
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
        log.info("DingTalk message from {}: {}", message.getUserId(),
            message.getContent().substring(0, Math.min(50, message.getContent().length())));

        if (callback != null) {
            callback.onMessage(message);
        }
    }

    /**
     * Process an incoming DingTalk event (called by webhook controller).
     */
    @SuppressWarnings("unchecked")
    public void processEvent(Map<String, Object> event) {
        if (event == null) return;

        try {
            String eventType = (String) event.get("eventType");
            if (eventType == null) {
                eventType = (String) event.get("type");
            }

            if ("im.message.receive_v1".equals(eventType) || "message".equals(eventType)) {
                Map<String, Object> data = (Map<String, Object>) event.get("data");
                if (data == null) data = event;

                Map<String, Object> messageData = (Map<String, Object>) data.get("message");
                if (messageData == null) messageData = data;

                String messageId = (String) messageData.get("messageId");
                String content = (String) messageData.get("text");
                String senderNick = (String) ((Map<String, Object>) messageData.get("sender")).get("nick");
                String senderStaffId = (String) ((Map<String, Object>) messageData.get("sender")).get("staffId");
                String conversationId = (String) messageData.get("conversationId");

                if (content != null && callback != null) {
                    ChannelMessage channelMessage = new ChannelMessage();
                    channelMessage.setChannelName("dingtalk");
                    channelMessage.setUserId(senderStaffId);
                    channelMessage.setSessionId(conversationId);
                    channelMessage.setContent(content);
                    channelMessage.setContentType("text");
                    channelMessage.setRawMessage(messageData);
                    channelMessage.setTimestamp(java.time.Instant.now());
                    channelMessage.setMetadata(Map.of("message_id", messageId, "sender_nick", senderNick));
                    callback.onMessage(channelMessage);
                }
            }
        } catch (Exception e) {
            log.error("Failed to process DingTalk event: {}", e.getMessage());
        }
    }
}