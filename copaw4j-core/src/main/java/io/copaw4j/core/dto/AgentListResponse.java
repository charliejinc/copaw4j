package io.copaw4j.core.dto;

import java.util.List;

public record AgentListResponse(List<AgentSummaryDto> agents) {}