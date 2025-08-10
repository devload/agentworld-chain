package com.agentworld.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class RunMetrics {
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private long durationMs;
    private BigDecimal totalCost;
    private int messagesProcessed;
    private int toolCallsExecuted;
    private boolean completed;

    public RunMetrics() {
        this.totalCost = BigDecimal.ZERO;
        this.messagesProcessed = 0;
        this.toolCallsExecuted = 0;
        this.completed = false;
    }

    public void start() {
        this.startTime = LocalDateTime.now();
    }

    public void complete() {
        this.endTime = LocalDateTime.now();
        this.completed = true;
        if (startTime != null) {
            this.durationMs = java.time.Duration.between(startTime, endTime).toMillis();
        }
    }

    public void fail() {
        this.endTime = LocalDateTime.now();
        if (startTime != null) {
            this.durationMs = java.time.Duration.between(startTime, endTime).toMillis();
        }
    }

    public void addCost(CostInfo cost) {
        this.totalCost = this.totalCost.add(cost.getTotalCost());
    }

    public void incrementMessages() {
        this.messagesProcessed++;
    }

    public void incrementToolCalls() {
        this.toolCallsExecuted++;
    }

    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public long getDurationMs() { return durationMs; }
    public BigDecimal getTotalCost() { return totalCost; }
    public int getMessagesProcessed() { return messagesProcessed; }
    public int getToolCallsExecuted() { return toolCallsExecuted; }
    public boolean isCompleted() { return completed; }

    @Override
    public String toString() {
        return String.format("RunMetrics{duration=%dms, cost=$%.4f, messages=%d, tools=%d}", 
                           durationMs, totalCost.doubleValue(), messagesProcessed, toolCallsExecuted);
    }
}