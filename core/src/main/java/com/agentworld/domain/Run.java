package com.agentworld.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Run {
    private final String id;
    private final String taskId;
    private final List<String> agentIds;
    private RunStatus status;
    private final RunMetrics metrics;
    private final Map<String, Object> context;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime completedAt;
    private String errorMessage;

    public Run(String taskId, List<String> agentIds) {
        this.id = UUID.randomUUID().toString();
        this.taskId = taskId;
        this.agentIds = agentIds;
        this.status = RunStatus.PENDING;
        this.metrics = new RunMetrics();
        this.context = new java.util.HashMap<>();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void start() {
        this.status = RunStatus.RUNNING;
        this.updatedAt = LocalDateTime.now();
        this.metrics.start();
    }

    public void pause() {
        this.status = RunStatus.PAUSED;
        this.updatedAt = LocalDateTime.now();
    }

    public void resume() {
        this.status = RunStatus.RUNNING;
        this.updatedAt = LocalDateTime.now();
    }

    public void complete() {
        this.status = RunStatus.DONE;
        this.completedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.metrics.complete();
    }

    public void fail(String errorMessage) {
        this.errorMessage = errorMessage;
        this.status = RunStatus.FAILED;
        this.completedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.metrics.fail();
    }

    public String getId() { return id; }
    public String getTaskId() { return taskId; }
    public List<String> getAgentIds() { return agentIds; }
    public RunStatus getStatus() { return status; }
    public RunMetrics getMetrics() { return metrics; }
    public Map<String, Object> getContext() { return context; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public String getErrorMessage() { return errorMessage; }
    public String getError() { return errorMessage; } // Alias for backward compatibility

    @Override
    public String toString() {
        return String.format("Run{id='%s', taskId='%s', status=%s, agents=%d}", 
                           id, taskId, status, agentIds.size());
    }
}