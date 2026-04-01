package io.copaw4j.core.channel;

import java.util.concurrent.CompletableFuture;

/**
 * Callback for channel message processing.
 */
@FunctionalInterface
public interface ChannelCallback {
    /**
     * Called when a message needs to be processed by the agent.
     * @param message The incoming message
     * @return CompletableFuture that completes when response is sent
     */
    CompletableFuture<Void> onMessage(ChannelMessage message);
}