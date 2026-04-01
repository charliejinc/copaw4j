package io.copaw4j.core.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.StreamOptions;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.message.TextBlock;
import io.copaw4j.core.agent.AgentFactory;
import io.copaw4j.core.agent.CoPaw4JAgentConfig;
import io.copaw4j.core.dto.ChatRequest;
import io.copaw4j.core.service.ProviderManagerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@RestController
@RequestMapping("/api/console")
public class ConsoleController {

    private final AgentFactory agentFactory;
    private final ProviderManagerService providerManager;
    private final Map<String, SseEmitter> activeSessions = new ConcurrentHashMap<>();
    private final Map<String, ReActAgent> sessionAgents = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ConsoleController(AgentFactory agentFactory, ProviderManagerService providerManager) {
        this.agentFactory = agentFactory;
        this.providerManager = providerManager;
    }

    @PostMapping("/chat")
    public ResponseEntity<SseEmitter> chat(@RequestBody ChatRequest request) {
        String sessionId = request.sessionId() != null ? request.sessionId() : "default";
        log.info("Chat request: session={}, user={}", sessionId, request.userId());

        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        activeSessions.put(sessionId, emitter);

        emitter.onCompletion(() -> activeSessions.remove(sessionId));
        emitter.onTimeout(() -> activeSessions.remove(sessionId));
        emitter.onError(e -> {
            log.error("SSE error for session {}", sessionId, e);
            activeSessions.remove(sessionId);
        });

        // Get or create agent for this session
        ReActAgent agent = getOrCreateAgent(sessionId, request);
        sessionAgents.put(sessionId, agent);

        // Process message asynchronously
        processChatAsync(sessionId, agent, request, emitter);

        return ResponseEntity.ok(emitter);
    }

    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> chatStream(
            @RequestParam String sessionId,
            @RequestParam String message) {
        log.info("Chat stream: session={}, message={}", sessionId, message);

        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        activeSessions.put(sessionId, emitter);

        emitter.onCompletion(() -> activeSessions.remove(sessionId));
        emitter.onTimeout(() -> activeSessions.remove(sessionId));
        emitter.onError(e -> {
            log.error("SSE stream error for session {}", sessionId, e);
            activeSessions.remove(sessionId);
        });

        // Create chat request from parameters
        ChatRequest request = new ChatRequest(sessionId, "stream-user", Map.of("content", message), false);

        ReActAgent agent = getOrCreateAgent(sessionId, request);
        sessionAgents.put(sessionId, agent);

        processChatAsync(sessionId, agent, request, emitter);

        return ResponseEntity.ok(emitter);
    }

    @PostMapping("/chat/stop")
    public ResponseEntity<?> stopChat(@RequestParam String chatId) {
        log.info("Stop chat: {}", chatId);
        SseEmitter emitter = activeSessions.get(chatId);
        if (emitter != null) {
            emitter.complete();
            activeSessions.remove(chatId);
        }

        // Interrupt agent if exists
        ReActAgent agent = sessionAgents.get(chatId);
        if (agent != null) {
            agent.interrupt();
            sessionAgents.remove(chatId);
        }

        return ResponseEntity.ok(Map.of("stopped", true));
    }

    @GetMapping("/push-messages")
    public ResponseEntity<?> getPushMessages() {
        return ResponseEntity.ok(Map.of("messages", new Object[]{}));
    }

    private ReActAgent getOrCreateAgent(String sessionId, ChatRequest request) {
        // Check if we have a cached agent for this session
        ReActAgent agent = sessionAgents.get(sessionId);
        if (agent != null) {
            return agent;
        }

        // Get active model from ProviderManagerService
        var activeModel = providerManager.getActiveModel();
        String providerId = activeModel != null ? activeModel.getProviderId() : "dashscope";
        String modelName = activeModel != null ? activeModel.getModel() : "qwen-plus";

        // Get provider config (API key and base URL)
        String apiKey = providerManager.getProviderApiKey(providerId);
        String baseUrl = providerManager.getProviderBaseUrl(providerId);

        CoPaw4JAgentConfig config = new CoPaw4JAgentConfig();
        config.setAgentId(sessionId);
        config.setName("CoPaw4J-" + sessionId);
        config.setModelProvider(providerId);
        config.setModelName(modelName);
        config.setApiKey(apiKey);
        config.setBaseUrl(baseUrl);

        return agentFactory.createAgent(config);
    }

    private void processChatAsync(String sessionId, ReActAgent agent, ChatRequest request, SseEmitter emitter) {
        try {
            String content = extractContent(request.input());
            log.info("Processing chat for session {}: {}", sessionId, content);

            // Create user message
            Msg userMsg = Msg.builder()
                    .id(UUID.randomUUID().toString())
                    .name(request.userId() != null ? request.userId() : "user")
                    .role(MsgRole.USER)
                    .content(TextBlock.builder().text(content).build())
                    .build();

            String responseId = "response_" + UUID.randomUUID().toString().substring(0, 8);
            String msgId = "msg_" + UUID.randomUUID().toString().substring(0, 8);
            long createdAt = System.currentTimeMillis() / 1000;
            int[] seqNum = {0}; // Use array to allow modification in lambda

            // Send initial response created event
            String responseCreated = String.format(
                    "{\"sequence_number\":%d,\"object\":\"response\",\"status\":\"created\",\"error\":null,\"id\":\"%s\",\"created_at\":%d,\"completed_at\":null,\"output\":null,\"usage\":null,\"session_id\":null}",
                    seqNum[0]++, responseId, createdAt);
            emitter.send(SseEmitter.event().data(responseCreated).build());

            // Send response in_progress event
            String responseInProgress = String.format(
                    "{\"sequence_number\":%d,\"object\":\"response\",\"status\":\"in_progress\",\"error\":null,\"id\":\"%s\",\"created_at\":%d,\"completed_at\":null,\"output\":null,\"usage\":null,\"session_id\":null}",
                    seqNum[0]++, responseId, createdAt);
            emitter.send(SseEmitter.event().data(responseInProgress).build());

            // Send message start event
            String messageStart = String.format(
                    "{\"sequence_number\":%d,\"object\":\"message\",\"status\":\"in_progress\",\"error\":null,\"id\":\"%s\",\"type\":\"message\",\"role\":\"assistant\",\"content\":[],\"code\":null,\"message\":null,\"usage\":null,\"metadata\":null}",
                    seqNum[0]++, msgId);
            emitter.send(SseEmitter.event().data(messageStart).build());

            final String finalMsgId = msgId;
            final int[] contentSeqNum = {0};
            final StringBuilder fullText = new StringBuilder();

            // Stream response using AgentScope ReActAgent
            agent.stream(userMsg, StreamOptions.defaults())
                    .doOnNext(event -> {
                        try {
                            String text = extractTextFromEvent(event);
                            if (text == null || text.isEmpty()) {
                                return;
                            }
                            fullText.append(text);
                            // Send content delta in AgentScope format
                            String contentDelta = String.format(
                                    "{\"sequence_number\":%d,\"object\":\"content\",\"status\":\"in_progress\",\"error\":null,\"type\":\"text\",\"index\":0,\"delta\":true,\"msg_id\":\"%s\",\"text\":\"%s\"}",
                                    contentSeqNum[0]++, finalMsgId, escapeJson(text));
                            emitter.send(SseEmitter.event().data(contentDelta).build());
                        } catch (Exception e) {
                            log.error("Error sending SSE event", e);
                        }
                    })
                    .doOnError(error -> {
                        log.error("Stream error for session {}", sessionId, error);
                        try {
                            String errorJson = String.format(
                                    "{\"sequence_number\":%d,\"object\":\"message\",\"status\":\"failed\",\"error\":null,\"id\":\"%s\",\"type\":\"message\",\"role\":\"assistant\",\"content\":[],\"code\":null,\"message\":\"%s\",\"usage\":null,\"metadata\":null}",
                                    seqNum[0]++, finalMsgId, escapeJson(error.getMessage()));
                            emitter.send(SseEmitter.event().data(errorJson).build());
                            emitter.complete();
                        } catch (Exception e) {
                            log.error("Failed to send error event", e);
                        }
                    })
                    .doOnComplete(() -> {
                        try {
                            // Send message completed event with full content
                            String messageComplete = String.format(
                                    "{\"sequence_number\":%d,\"object\":\"message\",\"status\":\"completed\",\"error\":null,\"id\":\"%s\",\"type\":\"message\",\"role\":\"assistant\",\"content\":[{\"sequence_number\":null,\"object\":\"content\",\"status\":null,\"error\":null,\"type\":\"text\",\"index\":0,\"delta\":false,\"msg_id\":null,\"text\":\"%s\"}],\"code\":null,\"message\":null,\"usage\":null,\"metadata\":null}",
                                    seqNum[0]++, finalMsgId, escapeJson(fullText.toString()));
                            emitter.send(SseEmitter.event().data(messageComplete).build());
                            emitter.complete();
                            log.info("Stream completed for session {}", sessionId);
                        } catch (Exception e) {
                            log.error("Failed to send completion event", e);
                        }
                    })
                    .subscribe();

        } catch (Exception e) {
            log.error("Chat processing error for session {}", sessionId, e);
            try {
                String errorJson = String.format(
                        "{\"sequence_number\":0,\"object\":\"message\",\"status\":\"failed\",\"error\":null,\"id\":\"msg_error\",\"type\":\"message\",\"role\":\"assistant\",\"content\":[],\"code\":null,\"message\":\"%s\",\"usage\":null,\"metadata\":null}",
                        escapeJson(e.getMessage()));
                emitter.send(SseEmitter.event().data(errorJson).build());
                emitter.complete();
            } catch (Exception ex) {
                log.error("Failed to send error", ex);
            }
        }
    }

    private String getModelName() {
        var activeModel = providerManager.getActiveModel();
        return activeModel != null ? activeModel.getModel() : "qwen-plus";
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private String extractTextFromEvent(io.agentscope.core.agent.Event event) {
        io.agentscope.core.message.Msg msg = event.getMessage();
        if (msg == null) return "";
        var content = msg.getContent();
        if (content == null) return "";
        StringBuilder sb = new StringBuilder();
        for (io.agentscope.core.message.ContentBlock block : content) {
            if (block instanceof io.agentscope.core.message.TextBlock) {
                sb.append(((io.agentscope.core.message.TextBlock) block).getText());
            }
        }
        return sb.toString();
    }

    private String extractContent(Object input) {
        if (input == null) return "";
        if (input instanceof String) return (String) input;
        try {
            if (input instanceof Map) {
                Map<?, ?> map = (Map<?, ?>) input;
                Object content = map.get("content");
                if (content instanceof String) return (String) content;
            }
            return objectMapper.writeValueAsString(input);
        } catch (Exception e) {
            return input.toString();
        }
    }

    private String eventToJson(Object event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (Exception e) {
            return "{\"type\":\"unknown\",\"message\":\"Failed to serialize event\"}";
        }
    }
}