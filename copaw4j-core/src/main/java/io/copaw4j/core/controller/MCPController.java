package io.copaw4j.core.controller;

import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/mcp")
public class MCPController {

    public MCPController() {
    }

    public record MCPClientInfo(
        String clientKey,
        String name,
        String command,
        List<String> args,
        boolean enabled,
        Map<String, String> env,
        String cacheDir
    ) {}

    public record MCPClientCreateRequest(
        String name,
        String command,
        List<String> args,
        Map<String, String> env,
        String cacheDir
    ) {}

    public record MCPClientUpdateRequest(
        String name,
        String command,
        List<String> args,
        boolean enabled,
        Map<String, String> env,
        String cacheDir
    ) {}

    @GetMapping
    public ResponseEntity<List<MCPClientInfo>> listMCPClients(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        return ResponseEntity.ok(loadMCPClients(effectiveAgentId));
    }

    @GetMapping("/{clientKey}")
    public ResponseEntity<?> getMCPClient(
            @PathVariable("clientKey") String clientKey,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<MCPClientInfo> clients = loadMCPClients(effectiveAgentId);

        return clients.stream()
            .filter(c -> c.clientKey().equals(clientKey))
            .findFirst()
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<MCPClientInfo> createMCPClient(
            @RequestBody MCPClientCreateRequest request,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<MCPClientInfo> clients = loadMCPClients(effectiveAgentId);

        String clientKey = UUID.randomUUID().toString();
        MCPClientInfo newClient = new MCPClientInfo(
            clientKey,
            request.name() != null ? request.name() : "New MCP Client",
            request.command() != null ? request.command() : "",
            request.args() != null ? request.args() : new ArrayList<>(),
            true,
            request.env() != null ? request.env() : new HashMap<>(),
            request.cacheDir() != null ? request.cacheDir() : ""
        );

        clients.add(newClient);
        saveMCPClients(effectiveAgentId, clients);
        return ResponseEntity.ok(newClient);
    }

    @PutMapping("/{clientKey}")
    public ResponseEntity<?> updateMCPClient(
            @PathVariable("clientKey") String clientKey,
            @RequestBody MCPClientUpdateRequest request,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<MCPClientInfo> clients = loadMCPClients(effectiveAgentId);

        List<MCPClientInfo> updated = new ArrayList<>();
        boolean found = false;
        for (MCPClientInfo client : clients) {
            if (client.clientKey().equals(clientKey)) {
                updated.add(new MCPClientInfo(
                    clientKey,
                    request.name() != null ? request.name() : client.name(),
                    request.command() != null ? request.command() : client.command(),
                    request.args() != null ? request.args() : client.args(),
                    request.enabled(),
                    request.env() != null ? request.env() : client.env(),
                    request.cacheDir() != null ? request.cacheDir() : client.cacheDir()
                ));
                found = true;
            } else {
                updated.add(client);
            }
        }

        if (!found) {
            return ResponseEntity.notFound().build();
        }

        saveMCPClients(effectiveAgentId, updated);
        return ResponseEntity.ok(updated.stream().filter(c -> c.clientKey().equals(clientKey)).findFirst().orElseThrow());
    }

    @PatchMapping("/{clientKey}/toggle")
    public ResponseEntity<?> toggleMCPClient(
            @PathVariable("clientKey") String clientKey,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<MCPClientInfo> clients = loadMCPClients(effectiveAgentId);

        List<MCPClientInfo> updated = new ArrayList<>();
        boolean found = false;
        boolean newEnabled = false;
        for (MCPClientInfo client : clients) {
            if (client.clientKey().equals(clientKey)) {
                newEnabled = !client.enabled();
                updated.add(new MCPClientInfo(
                    clientKey, client.name(), client.command(), client.args(), newEnabled,
                    client.env(), client.cacheDir()
                ));
                found = true;
            } else {
                updated.add(client);
            }
        }

        if (!found) {
            return ResponseEntity.notFound().build();
        }

        saveMCPClients(effectiveAgentId, updated);
        return ResponseEntity.ok(Map.of("enabled", newEnabled));
    }

    @DeleteMapping("/{clientKey}")
    public ResponseEntity<?> deleteMCPClient(
            @PathVariable("clientKey") String clientKey,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<MCPClientInfo> clients = loadMCPClients(effectiveAgentId);

        clients = clients.stream()
            .filter(c -> !c.clientKey().equals(clientKey))
            .toList();

        saveMCPClients(effectiveAgentId, clients);
        return ResponseEntity.ok(Map.of("message", "MCP client deleted"));
    }

    private List<MCPClientInfo> loadMCPClients(String agentId) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("mcp_clients.json");
        try {
            if (!configFile.toFile().exists()) {
                return new ArrayList<>();
            }
            MCPClientInfo[] array = JsonUtils.read(configFile, MCPClientInfo[].class);
            return array != null ? Arrays.asList(array) : new ArrayList<>();
        } catch (Exception e) {
            log.warn("Failed to load MCP clients for agent {}: {}", agentId, e.getMessage());
            return new ArrayList<>();
        }
    }

    private void saveMCPClients(String agentId, List<MCPClientInfo> clients) {
        Path configFile = PathUtils.getAgentWorkspace(agentId).resolve("mcp_clients.json");
        try {
            JsonUtils.write(configFile, clients);
        } catch (Exception e) {
            log.error("Failed to save MCP clients for agent {}: {}", agentId, e.getMessage());
        }
    }
}