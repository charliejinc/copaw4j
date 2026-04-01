package io.copaw4j.core.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateAgentRequest(
    String name,
    String description,
    String language,
    @JsonProperty("workspace_dir") String workspaceDir
) {}