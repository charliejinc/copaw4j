package io.copaw4j.core.controller;

import io.copaw4j.core.channel.ChannelManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@RestController
@RequestMapping("/api/messages")
public class MessagesController {

    private final ChannelManager channelManager;

    public MessagesController(ChannelManager channelManager) {
        this.channelManager = channelManager;
    }

    public record SendMessageRequest(
        String channel,
        String targetUser,
        String targetSession,
        String text
    ) {}

    public record SendMessageResponse(boolean success, String message) {}

    @PostMapping("/send")
    public ResponseEntity<?> sendMessage(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId,
        @RequestBody SendMessageRequest request
    ) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        log.info("API send_message (agent: {}): channel={} user={} session={} text_len={}",
            effectiveAgentId, request.channel(), request.targetUser(), request.targetSession(),
            request.text() != null ? request.text().length() : 0);

        // Validate request
        if (request.channel() == null || request.channel().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Channel is required"
            ));
        }

        if (request.text() == null || request.text().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Message text is required"
            ));
        }

        // 发送消息到指定渠道
        String channelName = request.channel();
        String targetUser = request.targetUser() != null ? request.targetUser() : "";
        String targetSession = request.targetSession() != null ? request.targetSession() : "";

        try {
            // 直接从 ChannelManager 获取 Channel 并发送
            if (channelManager.getChannel(channelName) != null) {
                CompletableFuture<Void> future = channelManager.sendMessage(channelName, targetUser, targetSession, request.text());
                // 等待发送完成（最多5秒超时）
                future.get(5, java.util.concurrent.TimeUnit.SECONDS);
                log.info("Message sent successfully via channel {} for agent {}", channelName, effectiveAgentId);
                return ResponseEntity.ok(new SendMessageResponse(true, "Message sent via " + channelName));
            } else {
                log.warn("Channel not found: {} for agent {}", channelName, effectiveAgentId);
                return ResponseEntity.ok(new SendMessageResponse(false, "Channel not found: " + channelName));
            }
        } catch (Exception e) {
            log.error("Failed to send message via channel {} for agent {}: {}", channelName, effectiveAgentId, e.getMessage());
            return ResponseEntity.ok(new SendMessageResponse(false, "Channel not available: " + e.getMessage()));
        }
    }
}
