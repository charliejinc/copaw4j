package io.copaw4j.core.dto;

public record AgentSummaryDto(
    String id,
    String name,
    String description,
    String workspaceDir,
    boolean enabled
) {}