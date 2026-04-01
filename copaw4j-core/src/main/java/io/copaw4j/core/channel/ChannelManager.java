package io.copaw4j.core.channel;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manager for all channels.
 */
@Slf4j
@Component
public class ChannelManager {

    private final Map<String, Channel> channels = new ConcurrentHashMap<>();

    /**
     * Register a channel.
     */
    public void registerChannel(Channel channel) {
        channels.put(channel.getName(), channel);
        log.info("Registered channel: {}", channel.getName());
    }

    /**
     * Get a channel by name.
     */
    public Channel getChannel(String name) {
        return channels.get(name);
    }

    /**
     * Get all channel names.
     */
    public List<String> getChannelNames() {
        return new ArrayList<>(channels.keySet());
    }

    /**
     * Start all channels.
     */
    public void startAll() {
        channels.values().forEach(channel -> {
            if (channel.isEnabled()) {
                try {
                    channel.start();
                } catch (Exception e) {
                    log.error("Failed to start channel: {}", channel.getName(), e);
                }
            }
        });
    }

    /**
     * Stop all channels.
     */
    public void stopAll() {
        channels.values().forEach(channel -> {
            try {
                channel.stop();
            } catch (Exception e) {
                log.error("Failed to stop channel: {}", channel.getName(), e);
            }
        });
    }

    /**
     * Send message via a specific channel.
     * @return CompletableFuture that completes when the message is sent
     */
    public CompletableFuture<Void> sendMessage(String channelName, String userId, String sessionId, String text) {
        Channel channel = channels.get(channelName);
        if (channel != null) {
            return channel.sendText(userId, sessionId, text);
        } else {
            log.warn("Channel not found: {}", channelName);
            return CompletableFuture.failedFuture(new RuntimeException("Channel not found: " + channelName));
        }
    }
}