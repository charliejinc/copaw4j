package io.copaw4j.core.controller;

import io.copaw4j.core.service.TokenUsageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/token-usage")
@RequiredArgsConstructor
public class TokenUsageController {

    private final TokenUsageService tokenUsageService;

    public record TokenUsageSummary(
        Map<String, Object> summary,
        List<Map<String, Object>> dailyBreakdown
    ) {}

    @GetMapping
    public ResponseEntity<TokenUsageSummary> getTokenUsage(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId,
        @RequestParam(value = "startDate", required = false) String startDateStr,
        @RequestParam(value = "endDate", required = false) String endDateStr,
        @RequestParam(value = "model", required = false) String model,
        @RequestParam(value = "provider", required = false) String provider
    ) {
        String effectiveAgentId = agentId != null ? agentId : "default";

        LocalDate endDate = endDateStr != null ? LocalDate.parse(endDateStr) : LocalDate.now();
        LocalDate startDate = startDateStr != null ? LocalDate.parse(startDateStr) : endDate.minusDays(30);

        TokenUsageService.UsageSummary usage = tokenUsageService.getUsageSummary(
            effectiveAgentId, startDate, endDate, provider, model);

        Map<String, Object> summaryMap = new LinkedHashMap<>();
        summaryMap.put("total_input_tokens", usage.totalInputTokens());
        summaryMap.put("total_output_tokens", usage.totalOutputTokens());
        summaryMap.put("total_tokens", usage.totalTokens());
        summaryMap.put("total_cost", Math.round(usage.totalCost() * 100.0) / 100.0);
        summaryMap.put("total_calls", usage.totalCalls());
        if (provider != null) {
            summaryMap.put("provider", provider);
        }
        if (model != null) {
            summaryMap.put("model", model);
        }

        List<Map<String, Object>> breakdown = new ArrayList<>();
        for (TokenUsageService.DailyUsage day : usage.dailyBreakdown()) {
            Map<String, Object> dayMap = new LinkedHashMap<>();
            dayMap.put("date", day.date());
            dayMap.put("input_tokens", day.totalInputTokens());
            dayMap.put("output_tokens", day.totalOutputTokens());
            dayMap.put("total_tokens", day.totalInputTokens() + day.totalOutputTokens());
            dayMap.put("cost", Math.round(day.totalCost() * 100.0) / 100.0);

            List<Map<String, Object>> modelBreakdown = new ArrayList<>();
            for (Map.Entry<String, TokenUsageService.ModelUsage> entry : day.byModel().entrySet()) {
                String[] parts = entry.getKey().split("/", 2);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("provider", parts[0]);
                m.put("model", parts.length > 1 ? parts[1] : entry.getKey());
                m.put("input_tokens", entry.getValue().inputTokens());
                m.put("output_tokens", entry.getValue().outputTokens());
                m.put("cost", Math.round(entry.getValue().cost() * 100.0) / 100.0);
                m.put("call_count", entry.getValue().callCount());
                modelBreakdown.add(m);
            }
            dayMap.put("by_model", modelBreakdown);
            breakdown.add(dayMap);
        }

        return ResponseEntity.ok(new TokenUsageSummary(summaryMap, breakdown));
    }

    @PostMapping("/record")
    public ResponseEntity<Map<String, Object>> recordUsage(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId,
        @RequestBody Map<String, Object> request
    ) {
        String effectiveAgentId = agentId != null ? agentId : "default";

        try {
            String providerId = (String) request.get("provider_id");
            String model = (String) request.get("model");
            int inputTokens = request.containsKey("input_tokens")
                ? ((Number) request.get("input_tokens")).intValue() : 0;
            int outputTokens = request.containsKey("output_tokens")
                ? ((Number) request.get("output_tokens")).intValue() : 0;
            double cost = request.containsKey("cost")
                ? ((Number) request.get("cost")).doubleValue() : 0.0;
            String sessionId = (String) request.get("session_id");

            if (providerId == null || model == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "provider_id and model are required"));
            }

            TokenUsageService.RecordUsageRequest usageRequest = new TokenUsageService.RecordUsageRequest(
                providerId, model, inputTokens, outputTokens, cost, sessionId
            );

            tokenUsageService.recordUsage(effectiveAgentId, usageRequest);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Usage recorded",
                "provider_id", providerId,
                "model", model,
                "input_tokens", inputTokens,
                "output_tokens", outputTokens
            ));
        } catch (Exception e) {
            log.error("Failed to record token usage", e);
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/providers")
    public ResponseEntity<List<Map<String, Object>>> getUsageByProvider(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId,
        @RequestParam(value = "startDate", required = false) String startDateStr,
        @RequestParam(value = "endDate", required = false) String endDateStr
    ) {
        String effectiveAgentId = agentId != null ? agentId : "default";

        LocalDate endDate = endDateStr != null ? LocalDate.parse(endDateStr) : LocalDate.now();
        LocalDate startDate = startDateStr != null ? LocalDate.parse(startDateStr) : endDate.minusDays(30);

        TokenUsageService.UsageSummary usage = tokenUsageService.getUsageSummary(
            effectiveAgentId, startDate, endDate);

        // Aggregate by provider
        Map<String, Map<String, Object>> byProvider = new LinkedHashMap<>();

        for (TokenUsageService.DailyUsage day : usage.dailyBreakdown()) {
            for (Map.Entry<String, TokenUsageService.ModelUsage> entry : day.byModel().entrySet()) {
                String[] parts = entry.getKey().split("/", 2);
                String providerId = parts[0];

                Map<String, Object> stats = byProvider.getOrDefault(providerId,
                    Map.of("provider_id", providerId, "total_input_tokens", 0L, "total_output_tokens", 0L,
                        "total_tokens", 0L, "total_cost", 0.0, "total_calls", 0));

                long newInput = ((Number) stats.get("total_input_tokens")).longValue() + entry.getValue().inputTokens();
                long newOutput = ((Number) stats.get("total_output_tokens")).longValue() + entry.getValue().outputTokens();
                double newCost = ((Number) stats.get("total_cost")).doubleValue() + entry.getValue().cost();
                int newCalls = ((Number) stats.get("total_calls")).intValue() + entry.getValue().callCount();

                byProvider.put(providerId, Map.of(
                    "provider_id", providerId,
                    "total_input_tokens", newInput,
                    "total_output_tokens", newOutput,
                    "total_tokens", newInput + newOutput,
                    "total_cost", Math.round(newCost * 100.0) / 100.0,
                    "total_calls", newCalls
                ));
            }
        }

        return ResponseEntity.ok(new ArrayList<>(byProvider.values()));
    }
}