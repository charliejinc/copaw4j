package io.copaw4j.core.service;

import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Service for tracking and aggregating LLM token usage.
 */
@Slf4j
@Service
public class TokenUsageService {

    // Usage record stored per agent workspace
    public record UsageRecord(
        String id,
        String providerId,
        String model,
        int inputTokens,
        int outputTokens,
        double cost,
        String timestamp,
        String sessionId,
        String agentId
    ) {}

    // Aggregated daily usage
    public record DailyUsage(
        String date,
        int totalInputTokens,
        int totalOutputTokens,
        double totalCost,
        Map<String, ModelUsage> byModel
    ) {}

    public record ModelUsage(
        int inputTokens,
        int outputTokens,
        double cost,
        int callCount
    ) {}

    // Summary for a date range
    public record UsageSummary(
        long totalInputTokens,
        long totalOutputTokens,
        long totalTokens,
        double totalCost,
        int totalCalls,
        List<DailyUsage> dailyBreakdown
    ) {}

    // Request to record usage
    public record RecordUsageRequest(
        String providerId,
        String model,
        int inputTokens,
        int outputTokens,
        double cost,
        String sessionId
    ) {}

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    /**
     * Record a token usage event.
     */
    public void recordUsage(String agentId, RecordUsageRequest request) {
        Path usageFile = getUsageFile(agentId);
        List<UsageRecord> records = loadRecords(usageFile);

        UsageRecord record = new UsageRecord(
            UUID.randomUUID().toString(),
            request.providerId(),
            request.model(),
            request.inputTokens(),
            request.outputTokens(),
            request.cost(),
            Instant.now().toString(),
            request.sessionId() != null ? request.sessionId() : "default",
            agentId
        );

        records.add(record);
        saveRecords(usageFile, records);
        log.debug("Recorded token usage: provider={}, model={}, input={}, output={}, cost={}",
            request.providerId(), request.model(), request.inputTokens(), request.outputTokens(), request.cost());
    }

    /**
     * Get usage summary for a date range.
     */
    public UsageSummary getUsageSummary(String agentId, LocalDate startDate, LocalDate endDate,
            String provider, String model) {
        Path usageFile = getUsageFile(agentId);
        List<UsageRecord> records = loadRecords(usageFile);

        // Filter by date range and optional provider/model
        List<UsageRecord> filtered = records.stream()
            .filter(r -> {
                LocalDate recordDate = LocalDate.parse(r.timestamp().substring(0, 10), DATE_FORMAT);
                boolean inRange = !recordDate.isBefore(startDate) && !recordDate.isAfter(endDate);
                if (!inRange) return false;
                if (provider != null && !provider.equals(r.providerId())) return false;
                if (model != null && !model.equals(r.model())) return false;
                return true;
            })
            .toList();

        // Aggregate by day
        Map<String, List<UsageRecord>> byDate = new LinkedHashMap<>();
        for (UsageRecord r : filtered) {
            String date = r.timestamp().substring(0, 10);
            byDate.computeIfAbsent(date, k -> new ArrayList<>()).add(r);
        }

        List<DailyUsage> dailyBreakdown = new ArrayList<>();
        long totalInput = 0, totalOutput = 0;
        double totalCost = 0;

        for (Map.Entry<String, List<UsageRecord>> entry : byDate.entrySet()) {
            Map<String, ModelUsage> byModel = new LinkedHashMap<>();
            int dayInput = 0, dayOutput = 0;
            double dayCost = 0;

            for (UsageRecord r : entry.getValue()) {
                dayInput += r.inputTokens();
                dayOutput += r.outputTokens();
                dayCost += r.cost();

                String modelKey = r.providerId() + "/" + r.model();
                ModelUsage mu = byModel.getOrDefault(modelKey,
                    new ModelUsage(0, 0, 0.0, 0));
                byModel.put(modelKey, new ModelUsage(
                    mu.inputTokens() + r.inputTokens(),
                    mu.outputTokens() + r.outputTokens(),
                    mu.cost() + r.cost(),
                    mu.callCount() + 1
                ));
            }

            dailyBreakdown.add(new DailyUsage(entry.getKey(), dayInput, dayOutput, dayCost, byModel));
            totalInput += dayInput;
            totalOutput += dayOutput;
            totalCost += dayCost;
        }

        return new UsageSummary(
            totalInput,
            totalOutput,
            totalInput + totalOutput,
            totalCost,
            filtered.size(),
            dailyBreakdown
        );
    }

    /**
     * Get usage summary for a specific provider/model within date range.
     */
    public UsageSummary getUsageSummary(String agentId, LocalDate startDate, LocalDate endDate) {
        return getUsageSummary(agentId, startDate, endDate, null, null);
    }

    private Path getUsageFile(String agentId) {
        return PathUtils.getAgentWorkspace(agentId).resolve("token_usage.json");
    }

    private List<UsageRecord> loadRecords(Path file) {
        try {
            if (!file.toFile().exists()) {
                return new ArrayList<>();
            }
            UsageRecord[] array = JsonUtils.read(file, UsageRecord[].class);
            return array != null ? Arrays.asList(array) : new ArrayList<>();
        } catch (Exception e) {
            log.warn("Failed to load token usage records: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    private void saveRecords(Path file, List<UsageRecord> records) {
        try {
            JsonUtils.write(file, records);
        } catch (Exception e) {
            log.error("Failed to save token usage records: {}", e.getMessage());
        }
    }
}