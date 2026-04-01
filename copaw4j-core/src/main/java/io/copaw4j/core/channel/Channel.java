package io.copaw4j.core.channel;

import java.util.concurrent.CompletableFuture;

/**
 * Unified interface for all message channels.
 */
public interface Channel {
    /**
     * Get channel name (e.g., "telegram", "discord", "console")
     */
    String getName();

    /**
     * Check if channel is enabled.
     */
    boolean isEnabled();

    /**
     * Start the channel (e.g., start webhook server, connect to bot).
     */
    void start() throws Exception;

    /**
     * Stop the channel.
     */
    void stop() throws Exception;

    /**
     * Send a text message to a user.
     */
    CompletableFuture<Void> sendText(String userId, String sessionId, String text);

    /**
     * Send a message with metadata.
     */
    CompletableFuture<Void> sendMessage(String userId, String sessionId, Object message);

    /**
     * Handle incoming message (called by the channel adapter).
     */
    void onMessage(ChannelMessage message, ChannelCallback callback);
}