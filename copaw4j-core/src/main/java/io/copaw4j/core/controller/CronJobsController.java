package io.copaw4j.core.controller;

import io.copaw4j.core.channel.ChannelManager;
import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;

@Slf4j
@RestController
@RequestMapping("/api/cron/jobs")
public class CronJobsController {

    private final ChannelManager channelManager;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);

    public CronJobsController(ChannelManager channelManager) {
        this.channelManager = channelManager;
    }

    // Job state tracking: jobId -> JobState
    private final Map<String, JobState> jobStates = new ConcurrentHashMap<>();

    // Scheduled futures: jobId -> ScheduledFuture
    private final Map<String, ScheduledFuture<?>> scheduledTasks = new ConcurrentHashMap<>();

    public record CronJobSpec(
        String id,
        String name,
        boolean enabled,
        String scheduleType,
        String cronExpression,
        String timezone,
        String taskType,
        String messageContent,
        String requestContent,
        String requestSessionId,
        String requestUserId,
        String dispatchType,
        String dispatchChannel,
        String dispatchTargetUserId,
        String dispatchTargetSessionId,
        String dispatchMode,
        int runtimeMaxConcurrency,
        int runtimeTimeoutSeconds,
        int runtimeMisfireGraceSeconds
    ) {}

    public record JobState(String state, String lastRun, String nextRun, String lastError) {}

    @GetMapping
    public ResponseEntity<List<CronJobSpec>> listCronJobs(
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        return ResponseEntity.ok(loadCronJobs(effectiveAgentId));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<?> getCronJob(
            @PathVariable("jobId") String jobId,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<CronJobSpec> jobs = loadCronJobs(effectiveAgentId);

        return jobs.stream()
            .filter(j -> j.id().equals(jobId))
            .findFirst()
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> createCronJob(
            @RequestBody CronJobSpec spec,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<CronJobSpec> jobs = loadCronJobs(effectiveAgentId);

        String jobId = spec.id() != null ? spec.id() : UUID.randomUUID().toString();
        CronJobSpec newJob = new CronJobSpec(
            jobId,
            spec.name() != null ? spec.name() : "New Job",
            spec.enabled(),
            spec.scheduleType() != null ? spec.scheduleType() : "cron",
            spec.cronExpression() != null ? spec.cronExpression() : "0 0 * * *",
            spec.timezone() != null ? spec.timezone() : "Asia/Shanghai",
            spec.taskType() != null ? spec.taskType() : "message",
            spec.messageContent() != null ? spec.messageContent() : "",
            spec.requestContent(),
            spec.requestSessionId(),
            spec.requestUserId(),
            spec.dispatchType() != null ? spec.dispatchType() : "channel",
            spec.dispatchChannel() != null ? spec.dispatchChannel() : "default",
            spec.dispatchTargetUserId(),
            spec.dispatchTargetSessionId(),
            spec.dispatchMode() != null ? spec.dispatchMode() : "dispatch",
            spec.runtimeMaxConcurrency(),
            spec.runtimeTimeoutSeconds(),
            spec.runtimeMisfireGraceSeconds()
        );

        jobs.add(newJob);
        saveCronJobs(effectiveAgentId, jobs);

        // 如果启用则调度任务
        if (newJob.enabled()) {
            scheduleJob(effectiveAgentId, newJob);
        }

        return ResponseEntity.ok(newJob);
    }

    @PutMapping("/{jobId}")
    public ResponseEntity<?> replaceCronJob(
            @PathVariable("jobId") String jobId,
            @RequestBody CronJobSpec spec,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<CronJobSpec> jobs = loadCronJobs(effectiveAgentId);

        List<CronJobSpec> updated = new ArrayList<>();
        boolean found = false;
        for (CronJobSpec job : jobs) {
            if (job.id().equals(jobId)) {
                updated.add(spec);
                found = true;
            } else {
                updated.add(job);
            }
        }

        if (!found) {
            return ResponseEntity.notFound().build();
        }

        saveCronJobs(effectiveAgentId, updated);

        // 取消旧任务并重新调度
        cancelJob(jobId);
        if (spec.enabled()) {
            scheduleJob(effectiveAgentId, spec);
        }

        return ResponseEntity.ok(spec);
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<?> deleteCronJob(
            @PathVariable("jobId") String jobId,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<CronJobSpec> jobs = loadCronJobs(effectiveAgentId);

        jobs = jobs.stream()
            .filter(j -> !j.id().equals(jobId))
            .toList();

        saveCronJobs(effectiveAgentId, jobs);

        // 取消任务
        cancelJob(jobId);
        jobStates.remove(jobId);

        return ResponseEntity.ok(Map.of("deleted", true));
    }

    @PostMapping("/{jobId}/pause")
    public ResponseEntity<?> pauseCronJob(
            @PathVariable("jobId") String jobId,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        return toggleJobEnabled(agentId, jobId, false);
    }

    @PostMapping("/{jobId}/resume")
    public ResponseEntity<?> resumeCronJob(
            @PathVariable("jobId") String jobId,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        return toggleJobEnabled(agentId, jobId, true);
    }

    @PostMapping("/{jobId}/run")
    public ResponseEntity<?> runCronJob(
            @PathVariable("jobId") String jobId,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        log.info("Manually triggered cron job: {} for agent: {}", jobId, effectiveAgentId);

        List<CronJobSpec> jobs = loadCronJobs(effectiveAgentId);
        CronJobSpec job = jobs.stream()
            .filter(j -> j.id().equals(jobId))
            .findFirst()
            .orElse(null);

        if (job == null) {
            return ResponseEntity.notFound().build();
        }

        // 立即执行任务
        executeJob(effectiveAgentId, job);

        return ResponseEntity.ok(Map.of("triggered", true, "job_id", jobId, "executed_at", Instant.now().toString()));
    }

    @GetMapping("/{jobId}/state")
    public ResponseEntity<?> getCronJobState(
            @PathVariable("jobId") String jobId,
            @RequestHeader(value = "X-Agent-Id", required = false) String agentId) {
        String effectiveAgentId = agentId != null ? agentId : "default";

        // 从 jobs.json 加载获取 schedule 信息
        List<CronJobSpec> jobs = loadCronJobs(effectiveAgentId);
        CronJobSpec job = jobs.stream()
            .filter(j -> j.id().equals(jobId))
            .findFirst()
            .orElse(null);

        JobState state = jobStates.get(jobId);
        if (state == null) {
            // 没有执行记录，检查是否应该调度
            if (job != null && job.enabled()) {
                String nextRun = calculateNextRun(job.cronExpression(), job.timezone());
                Map<String, Object> result = new HashMap<>();
                result.put("job_id", jobId);
                result.put("state", "scheduled");
                result.put("last_run", null);
                result.put("next_run", nextRun);
                return ResponseEntity.ok(result);
            }
            Map<String, Object> result = new HashMap<>();
            result.put("job_id", jobId);
            result.put("state", "not_found");
            result.put("last_run", null);
            result.put("next_run", null);
            return ResponseEntity.ok(result);
        }

        String nextRun = "idle";
        if (job != null && job.enabled()) {
            nextRun = calculateNextRun(job.cronExpression(), job.timezone());
        }

        return ResponseEntity.ok(Map.of(
            "job_id", jobId,
            "state", state.state(),
            "last_run", state.lastRun(),
            "next_run", nextRun,
            "last_error", state.lastError() != null ? state.lastError() : ""
        ));
    }

    private ResponseEntity<?> toggleJobEnabled(String agentId, String jobId, boolean enabled) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        List<CronJobSpec> jobs = loadCronJobs(effectiveAgentId);

        List<CronJobSpec> updated = new ArrayList<>();
        boolean found = false;
        for (CronJobSpec job : jobs) {
            if (job.id().equals(jobId)) {
                updated.add(new CronJobSpec(
                    job.id(), job.name(), enabled,
                    job.scheduleType(), job.cronExpression(), job.timezone(),
                    job.taskType(), job.messageContent(), job.requestContent(),
                    job.requestSessionId(), job.requestUserId(),
                    job.dispatchType(), job.dispatchChannel(),
                    job.dispatchTargetUserId(), job.dispatchTargetSessionId(),
                    job.dispatchMode(), job.runtimeMaxConcurrency(),
                    job.runtimeTimeoutSeconds(), job.runtimeMisfireGraceSeconds()
                ));
                found = true;

                if (enabled) {
                    scheduleJob(effectiveAgentId, updated.get(updated.size() - 1));
                } else {
                    cancelJob(jobId);
                }
            } else {
                updated.add(job);
            }
        }

        if (!found) {
            return ResponseEntity.notFound().build();
        }

        saveCronJobs(effectiveAgentId, updated);
        return ResponseEntity.ok(Map.of("enabled", enabled));
    }

    private void scheduleJob(String agentId, CronJobSpec job) {
        if (job.scheduleType() == null || !"cron".equals(job.scheduleType())) {
            // 非 cron 类型暂不支持自动调度
            return;
        }

        String cronExpr = job.cronExpression();
        if (cronExpr == null || cronExpr.isBlank()) {
            cronExpr = "0 0 * * *";
        }

        long delayMs = calculateDelayToNextRun(cronExpr, job.timezone());
        if (delayMs < 0) {
            log.warn("Cannot schedule job {}: invalid cron expression: {}", job.id(), cronExpr);
            return;
        }

        // 取消已存在的任务
        cancelJob(job.id());

        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(
            () -> executeJob(agentId, job),
            delayMs,
            getCronPeriodMs(cronExpr),
            TimeUnit.MILLISECONDS
        );
        scheduledTasks.put(job.id(), future);

        String nextRun = calculateNextRun(cronExpr, job.timezone());
        jobStates.put(job.id(), new JobState("scheduled", null, nextRun, null));
        log.info("Scheduled job {} with delay {}ms, next run: {}", job.id(), delayMs, nextRun);
    }

    private void cancelJob(String jobId) {
        ScheduledFuture<?> future = scheduledTasks.remove(jobId);
        if (future != null) {
            future.cancel(false);
        }
    }

    private void executeJob(String agentId, CronJobSpec job) {
        String jobId = job.id();
        log.info("Executing cron job: {} for agent: {}", jobId, agentId);

        // 更新状态为运行中
        jobStates.put(jobId, new JobState("running", Instant.now().toString(),
            calculateNextRun(job.cronExpression(), job.timezone()), null));

        try {
            if ("message".equals(job.taskType())) {
                // 发送消息
                String channel = job.dispatchChannel() != null ? job.dispatchChannel() : "console";
                String targetUser = job.dispatchTargetUserId() != null ? job.dispatchTargetUserId() : "";
                String targetSession = job.dispatchTargetSessionId() != null ? job.dispatchTargetSessionId() : "";
                String message = job.messageContent() != null ? job.messageContent() : "";

                if (channelManager.getChannel(channel) != null) {
                    channelManager.sendMessage(channel, targetUser, targetSession, message)
                        .get(job.runtimeTimeoutSeconds() > 0 ? job.runtimeTimeoutSeconds() : 30, TimeUnit.SECONDS);
                    log.info("Job {} completed successfully", jobId);
                } else {
                    log.warn("Channel {} not available for job {}", channel, jobId);
                }
            }
            // 更新状态为完成
            jobStates.put(jobId, new JobState("completed", Instant.now().toString(),
                calculateNextRun(job.cronExpression(), job.timezone()), null));
        } catch (Exception e) {
            log.error("Job {} failed: {}", jobId, e.getMessage());
            jobStates.put(jobId, new JobState("failed", Instant.now().toString(),
                calculateNextRun(job.cronExpression(), job.timezone()), e.getMessage()));
        }
    }

    private long calculateDelayToNextRun(String cronExpr, String timezone) {
        try {
            // 简单解析 cron 表达式 (5字段: 分 时 日 月 周)
            // 例如: "0 0 * * *" = 每天午夜
            String[] parts = cronExpr.trim().split("\\s+");
            if (parts.length < 5) {
                return -1;
            }

            ZoneId zone = timezone != null ? ZoneId.of(timezone) : ZoneId.systemDefault();
            ZonedDateTime now = ZonedDateTime.now(zone);
            ZonedDateTime next = now.plusMinutes(1).withSecond(0).withNano(0);

            int minute = parseCronField(parts[0], 0, 59);
            int hour = parseCronField(parts[1], 0, 23);
            int dayOfMonth = parseCronField(parts[2], 1, 31);
            int month = parseCronField(parts[3], 1, 12);
            int dayOfWeek = parseCronField(parts[4], 0, 6);

            // 找到下一个匹配的时间
            for (int i = 0; i < 366 * 24 * 60; i++) { // 最多搜索一年
                next = next.plusMinutes(1);

                if (month >= 1 && month <= 12 && next.getMonthValue() != month) continue;
                if (dayOfMonth >= 1 && dayOfMonth <= 31 && next.getDayOfMonth() != dayOfMonth) continue;
                if (dayOfWeek >= 0 && dayOfWeek <= 6 && next.getDayOfWeek().getValue() != (dayOfWeek == 0 ? 7 : dayOfWeek)) continue;
                if (hour >= 0 && hour <= 23 && next.getHour() != hour) continue;
                if (minute >= 0 && minute <= 59 && next.getMinute() != minute) continue;

                // 找到匹配
                return ChronoUnit.MILLIS.between(now, next);
            }
        } catch (Exception e) {
            log.error("Failed to parse cron expression: {}: {}", cronExpr, e.getMessage());
        }
        return -1;
    }

    private int parseCronField(String field, int min, int max) {
        if (field == null || field.isEmpty() || "*".equals(field)) {
            return -1; // 通配符
        }
        try {
            int value = Integer.parseInt(field);
            return (value >= min && value <= max) ? value : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private long getCronPeriodMs(String cronExpr) {
        // 估算周期（不精确，用于固定频率调度）
        // 默认 1 小时
        return TimeUnit.HOURS.toMillis(1);
    }

    private String calculateNextRun(String cronExpr, String timezone) {
        long delayMs = calculateDelayToNextRun(cronExpr, timezone);
        if (delayMs < 0) {
            return "unknown";
        }
        ZoneId zone = timezone != null ? ZoneId.of(timezone) : ZoneId.systemDefault();
        ZonedDateTime next = ZonedDateTime.now(zone).plus(delayMs, java.time.temporal.ChronoUnit.MILLIS);
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(next);
    }

    private List<CronJobSpec> loadCronJobs(String agentId) {
        Path jobsFile = PathUtils.getAgentWorkspace(agentId).resolve("jobs.json");
        try {
            if (!jobsFile.toFile().exists()) {
                return new ArrayList<>();
            }
            CronJobSpec[] array = JsonUtils.read(jobsFile, CronJobSpec[].class);
            return array != null ? Arrays.asList(array) : new ArrayList<>();
        } catch (Exception e) {
            log.warn("Failed to load cron jobs for agent {}: {}", agentId, e.getMessage());
            return new ArrayList<>();
        }
    }

    private void saveCronJobs(String agentId, List<CronJobSpec> jobs) {
        Path jobsFile = PathUtils.getAgentWorkspace(agentId).resolve("jobs.json");
        try {
            JsonUtils.write(jobsFile, jobs);
        } catch (Exception e) {
            log.error("Failed to save cron jobs for agent {}: {}", agentId, e.getMessage());
        }
    }
}