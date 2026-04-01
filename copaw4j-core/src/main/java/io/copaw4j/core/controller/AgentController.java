package io.copaw4j.core.controller;

import io.copaw4j.core.dto.*;
import io.copaw4j.core.service.AgentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping
    public ResponseEntity<AgentListResponse> listAgents() {
        List<AgentService.AgentSummary> summaries = agentService.listAgents();
        List<AgentSummaryDto> agents = summaries.stream()
            .map(s -> new AgentSummaryDto(s.id(), s.name(), s.description(), s.workspaceDir(), s.enabled()))
            .toList();
        return ResponseEntity.ok(new AgentListResponse(agents));
    }

    @GetMapping("/{agentId}")
    public ResponseEntity<?> getAgent(@PathVariable("agentId") String agentId) {
        try {
            var config = agentService.loadAgentConfig(agentId);
            return ResponseEntity.ok(config);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("detail", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> createAgent(@RequestBody CreateAgentRequest request) {
        try {
            var config = agentService.createAgent(
                request.name(),
                request.description(),
                request.language()
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(config);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("detail", e.getMessage()));
        }
    }

    @DeleteMapping("/{agentId}")
    public ResponseEntity<?> deleteAgent(@PathVariable("agentId") String agentId) {
        if ("default".equals(agentId)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("detail", "Cannot delete the default agent"));
        }
        return ResponseEntity.ok(Map.of("success", true, "agent_id", agentId));
    }
}