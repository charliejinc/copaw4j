package io.copaw4j.core.channel;

import lombok.Data;

import java.time.Instant;
import java.util.Map;

/**
 * Unified message format for all channels.
 */
@Data
public class ChannelMessage {
    private String channelName;
    private String userId;
    private String sessionId;
    private String content;
    private String contentType;  // text, image, audio, etc.
    private Object rawMessage;  // Original channel-specific message
    private Instant timestamp;
    private Map<String, Object> metadata;
}