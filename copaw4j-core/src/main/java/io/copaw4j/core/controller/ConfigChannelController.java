package io.copaw4j.core.controller;

import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.*;

/**
 * REST controller for channel configuration.
 * Provides channel types list and channel configurations.
 */
@Slf4j
@RestController
@RequestMapping("/api/config")
public class ConfigChannelController {

    private static final Path CHANNELS_FILE = PathUtils.getHomeDir().resolve("channels.json");

    @SuppressWarnings("unchecked")
    private Map<String, Object> loadChannels() {
        try {
            if (!CHANNELS_FILE.toFile().exists()) {
                return new HashMap<>();
            }
            return JsonUtils.read(CHANNELS_FILE, Map.class);
        } catch (Exception e) {
            log.warn("Failed to load channels config", e);
            return new HashMap<>();
        }
    }

    private void saveChannels(Map<String, Object> channels) {
        try {
            JsonUtils.write(CHANNELS_FILE, channels);
        } catch (Exception e) {
            log.error("Failed to save channels config", e);
        }
    }

    @GetMapping("/channels/types")
    public ResponseEntity<List<String>> listChannelTypes() {
        return ResponseEntity.ok(List.of(
            "telegram",
            "discord",
            "feishu",
            "dingtalk",
            "weixin"
        ));
    }

    @GetMapping("/channels")
    public ResponseEntity<Map<String, Object>> getChannels() {
        Map<String, Object> channels = loadChannels();
        return ResponseEntity.ok(channels);
    }

    @PutMapping("/channels")
    public ResponseEntity<Map<String, Object>> updateChannels(@RequestBody Map<String, Object> body) {
        saveChannels(body);
        return ResponseEntity.ok(body);
    }

    @GetMapping("/channels/{channelName}")
    public ResponseEntity<?> getChannel(@PathVariable("channelName") String channelName) {
        Map<String, Object> channels = loadChannels();
        Object channel = channels.get(channelName);
        if (channel == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(channel);
    }

    @PutMapping("/channels/{channelName}")
    public ResponseEntity<Map<String, Object>> updateChannel(
            @PathVariable("channelName") String channelName,
            @RequestBody Map<String, Object> body) {
        Map<String, Object> channels = loadChannels();
        channels.put(channelName, body);
        saveChannels(channels);
        return ResponseEntity.ok(body);
    }

    @DeleteMapping("/channels/{channelName}")
    public ResponseEntity<Map<String, Object>> deleteChannel(@PathVariable("channelName") String channelName) {
        Map<String, Object> channels = loadChannels();
        channels.remove(channelName);
        saveChannels(channels);
        return ResponseEntity.ok(Map.of("deleted", true));
    }

    // Weixin QRCode endpoints
    @GetMapping("/channels/weixin/qrcode")
    public ResponseEntity<Map<String, Object>> getWeixinQrcode() {
        // Load WeChat channel config to check if it's configured
        @SuppressWarnings("unchecked")
        Map<String, Object> channels = loadChannels();
        @SuppressWarnings("unchecked")
        Map<String, Object> weixinConfig = (Map<String, Object>) channels.get("weixin");

        if (weixinConfig == null || weixinConfig.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                "qrcode_url", "",
                "status", "not_configured",
                "message", "WeChat channel is not configured"
            ));
        }

        // In production, this would generate a QR code via WeChat Work API
        // For now, return a placeholder response
        String corpId = (String) weixinConfig.getOrDefault("corp_id", "");
        String agentId = (String) weixinConfig.getOrDefault("agent_id", "");

        return ResponseEntity.ok(Map.of(
            "qrcode_url", "",
            "status", "inactive",
            "corp_id", corpId,
            "agent_id", agentId,
            "message", "WeChat QRCode login requires WeChat Work API integration"
        ));
    }

    @GetMapping("/channels/weixin/qrcode/status")
    public ResponseEntity<Map<String, Object>> getWeixinQrcodeStatus(@RequestParam String qrcode) {
        // In production, this would poll WeChat Work API for scan status
        // For now, return inactive status
        return ResponseEntity.ok(Map.of(
            "status", "inactive",
            "openid", "",
            "message", "WeChat QRCode status requires WeChat Work API integration"
        ));
    }

    @PostMapping("/channels/weixin/qrcode/generate")
    public ResponseEntity<Map<String, Object>> generateWeixinQrcode() {
        // Load WeChat config
        @SuppressWarnings("unchecked")
        Map<String, Object> channels = loadChannels();
        @SuppressWarnings("unchecked")
        Map<String, Object> weixinConfig = (Map<String, Object>) channels.get("weixin");

        if (weixinConfig == null) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "WeChat channel not configured"
            ));
        }

        // Generate a UUID for the QR code session
        String sessionId = UUID.randomUUID().toString();

        return ResponseEntity.ok(Map.of(
            "session_id", sessionId,
            "qrcode_url", "",
            "expires_in", 300,
            "message", "QRCode generation requires WeChat Work API integration"
        ));
    }
}