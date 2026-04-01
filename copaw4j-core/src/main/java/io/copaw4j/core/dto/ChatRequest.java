package io.copaw4j.core.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ChatRequest(
    @JsonProperty("session_id") String sessionId,
    @JsonProperty("user_id") String userId,
    Object input,
    Boolean reconnect
) {}