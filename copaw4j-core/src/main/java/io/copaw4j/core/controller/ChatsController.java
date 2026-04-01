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
@RequestMapping("/api/chats")
public class ChatsController {

    public ChatsController() {
    }

    public record ChatSpec(
        String id,
        String session_id,
        String user_id,
        String channel,
        String name,
        String created_at,
        String updated_at,
        String status
    ) {}

    public record CreateChatRequest(
        String user_id,
        String channel,
        String name
    ) {}

    public record ChatHistory(
        List<Message> messages,
        String status
    ) {}

    public record Message(
        String role,
        Object content
    ) {}

    public record DeleteResponse(boolean success, String chat_id) {}

    @GetMapping
    public ResponseEntity<?> listChats(
            @RequestParam(value = "user_id", required = false) String userId,
            @RequestParam(value = "channel", required = false) String channel) {
        try {
            String agentId = "default";
            List<ChatSpec> chats = loadChats(agentId);

            if (userId != null) {
                chats = chats.stream()
                    .filter(c -> userId.equals(c.user_id()))
                    .toList();
            }
            if (channel != null) {
                chats = chats.stream()
                    .filter(c -> channel.equals(c.channel()))
                    .toList();
            }

            return ResponseEntity.ok(chats);
        } catch (Exception e) {
            log.error("Error in listChats", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage(), "type", e.getClass().getName()));
        }
    }

    @GetMapping("/{chatId}")
    public ResponseEntity<?> getChat(
            @PathVariable("chatId") String chatId,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        try {
            String effectiveAgentId = agentId != null ? agentId : "default";
            List<ChatSpec> chats = loadChats(effectiveAgentId);

            Optional<ChatSpec> chat = chats.stream()
                .filter(c -> c.id().equals(chatId))
                .findFirst();

            if (chat.isEmpty()) {
                return ResponseEntity.notFound().build();
            }

            ChatHistory history = loadChatHistory(effectiveAgentId, chatId);
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            log.error("Error in getChat", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> createChat(
            @RequestBody CreateChatRequest request,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        String chatId = UUID.randomUUID().toString();
        String now = java.time.Instant.now().toString();

        ChatSpec chat = new ChatSpec(
            chatId,
            request.channel() + ":" + request.user_id(),
            request.user_id(),
            request.channel() != null ? request.channel() : "default",
            request.name() != null ? request.name() : "New Chat",
            now,
            now,
            "idle"
        );

        saveChat(effectiveAgentId, chat);
        return ResponseEntity.ok(chat);
    }

    @PutMapping("/{chatId}")
    public ResponseEntity<?> updateChat(
            @PathVariable("chatId") String chatId,
            @RequestBody Map<String, Object> updates,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<ChatSpec> chats = loadChats(effectiveAgentId);

        List<ChatSpec> updated = new ArrayList<>();
        for (ChatSpec chat : chats) {
            if (chat.id().equals(chatId)) {
                ChatSpec updatedChat = new ChatSpec(
                    chat.id(),
                    chat.session_id(),
                    updates.containsKey("user_id") ? (String) updates.get("user_id") : chat.user_id(),
                    updates.containsKey("channel") ? (String) updates.get("channel") : chat.channel(),
                    updates.containsKey("name") ? (String) updates.get("name") : chat.name(),
                    chat.created_at(),
                    java.time.Instant.now().toString(),
                    updates.containsKey("status") ? (String) updates.get("status") : chat.status()
                );
                updated.add(updatedChat);
            } else {
                updated.add(chat);
            }
        }

        saveChats(effectiveAgentId, updated);
        return ResponseEntity.ok(updated.stream().filter(c -> c.id().equals(chatId)).findFirst().orElseThrow());
    }

    @DeleteMapping("/{chatId}")
    public ResponseEntity<?> deleteChat(
            @PathVariable("chatId") String chatId,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<ChatSpec> chats = loadChats(effectiveAgentId);

        chats = chats.stream()
            .filter(c -> !c.id().equals(chatId))
            .toList();

        saveChats(effectiveAgentId, chats);
        return ResponseEntity.ok(new DeleteResponse(true, chatId));
    }

    @PostMapping("/batch-delete")
    public ResponseEntity<?> batchDeleteChats(
            @RequestBody List<String> chatIds,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<ChatSpec> chats = loadChats(effectiveAgentId);

        chats = chats.stream()
            .filter(c -> !chatIds.contains(c.id()))
            .toList();

        saveChats(effectiveAgentId, chats);
        return ResponseEntity.ok(Map.of("success", true, "deleted_count", chatIds.size()));
    }

    private List<ChatSpec> loadChats(String agentId) {
        Path chatsFile = PathUtils.getAgentWorkspace(agentId).resolve("chats.json");
        try {
            if (!chatsFile.toFile().exists()) {
                return new ArrayList<>();
            }
            ChatSpec[] array = JsonUtils.read(chatsFile, ChatSpec[].class);
            return array != null ? Arrays.asList(array) : new ArrayList<>();
        } catch (Exception e) {
            log.warn("Failed to load chats for agent {}: {}", agentId, e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    private void saveChat(String agentId, ChatSpec chat) {
        List<ChatSpec> chats = loadChats(agentId);
        chats.add(chat);
        saveChats(agentId, chats);
    }

    private void saveChats(String agentId, List<ChatSpec> chats) {
        Path chatsFile = PathUtils.getAgentWorkspace(agentId).resolve("chats.json");
        try {
            JsonUtils.write(chatsFile, chats);
        } catch (Exception e) {
            log.error("Failed to save chats for agent {}: {}", agentId, e.getMessage());
        }
    }

    private ChatHistory loadChatHistory(String agentId, String chatId) {
        Path historyFile = PathUtils.getAgentWorkspace(agentId).resolve("sessions").resolve(chatId + ".json");
        try {
            if (!historyFile.toFile().exists()) {
                return new ChatHistory(new ArrayList<>(), "idle");
            }
            return JsonUtils.read(historyFile, ChatHistory.class);
        } catch (Exception e) {
            log.warn("Failed to load chat history for {}: {}", chatId, e.getMessage());
            return new ChatHistory(new ArrayList<>(), "idle");
        }
    }
}