package io.copaw4j.core.controller;

import io.copaw4j.core.channel.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for webhook events from messaging platforms.
 * Routes incoming webhook events to the appropriate Channel implementation.
 */
@Slf4j
@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

    @Autowired(required = false)
    private TelegramChannel telegramChannel;

    @Autowired(required = false)
    private DiscordChannel discordChannel;

    @Autowired(required = false)
    private DingTalkChannel dingTalkChannel;

    @Autowired(required = false)
    private FeishuChannel feishuChannel;

    // ========== Telegram Webhook ==========

    @PostMapping("/telegram")
    public ResponseEntity<?> handleTelegramWebhook(@RequestBody Map<String, Object> update) {
        try {
            if (telegramChannel != null) {
                telegramChannel.processUpdate(update);
                return ResponseEntity.ok(Map.of("ok", true));
            }
            log.warn("Telegram channel not configured");
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Failed to process Telegram webhook", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    // ========== Discord Webhook ==========

    @PostMapping("/discord")
    public ResponseEntity<?> handleDiscordWebhook(
            @RequestBody Map<String, Object> event,
            @RequestHeader(value = "X-Signature-Ed25519", required = false) String signature,
            @RequestHeader(value = "X-Signature-Timestamp", required = false) String timestamp) {
        try {
            if (discordChannel != null) {
                discordChannel.processWebhookEvent(event);
                return ResponseEntity.ok(Map.of("ok", true));
            }
            log.warn("Discord channel not configured");
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Failed to process Discord webhook", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    // ========== DingTalk Webhook ==========

    @PostMapping("/dingtalk")
    public ResponseEntity<?> handleDingTalkWebhook(@RequestBody Map<String, Object> event) {
        try {
            if (dingTalkChannel != null) {
                dingTalkChannel.processEvent(event);
                return ResponseEntity.ok(Map.of("ok", true));
            }
            log.warn("DingTalk channel not configured");
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Failed to process DingTalk webhook", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    // ========== Feishu Webhook ==========

    @PostMapping("/feishu")
    public ResponseEntity<?> handleFeishuWebhook(@RequestBody Map<String, Object> event) {
        try {
            if (feishuChannel != null) {
                feishuChannel.processEvent(event);
                return ResponseEntity.ok(Map.of("ok", true));
            }
            log.warn("Feishu channel not configured");
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Failed to process Feishu webhook", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }
}