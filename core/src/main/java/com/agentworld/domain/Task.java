package com.agentworld.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Task {
    private final String id;
    private final TaskType type;
    private final String input;
    private final String goal;
    private final List<String> constraints;
    private final TaskPriority priority;
    private final LocalDateTime deadline;
    private final String ownerId; // team or agent ID
    private TaskStatus status;
    private String assignedAgentId;
    private final Map<String, Object> context;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String result;
    private String errorMessage;

    public Task(TaskType type, String input, String goal, List<String> constraints, 
                TaskPriority priority, LocalDateTime deadline, String ownerId) {
        this.id = UUID.randomUUID().toString();
        this.type = type;
        this.input = input;
        this.goal = goal;
        this.constraints = constraints;
        this.priority = priority;
        this.deadline = deadline;
        this.ownerId = ownerId;
        this.status = TaskStatus.PENDING;
        this.context = new java.util.HashMap<>();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void assign(String agentId) {
        this.assignedAgentId = agentId;
        this.status = TaskStatus.ASSIGNED;
        this.updatedAt = LocalDateTime.now();
    }

    public void start() {
        this.status = TaskStatus.RUNNING;
        this.updatedAt = LocalDateTime.now();
    }

    public void complete(String result) {
        this.result = result;
        this.status = TaskStatus.COMPLETED;
        this.updatedAt = LocalDateTime.now();
    }

    public void fail(String errorMessage) {
        this.errorMessage = errorMessage;
        this.status = TaskStatus.FAILED;
        this.updatedAt = LocalDateTime.now();
    }

    public void cancel() {
        this.status = TaskStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();
    }

    public String getId() { return id; }
    public TaskType getType() { return type; }
    public String getInput() { return input; }
    public String getGoal() { return goal; }
    public List<String> getConstraints() { return constraints; }
    public TaskPriority getPriority() { return priority; }
    public LocalDateTime getDeadline() { return deadline; }
    public String getOwnerId() { return ownerId; }
    public TaskStatus getStatus() { return status; }
    public String getAssignedAgentId() { return assignedAgentId; }
    public Map<String, Object> getContext() { return context; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public String getResult() { return result; }
    public String getErrorMessage() { return errorMessage; }

    @Override
    public String toString() {
        return String.format("Task{id='%s', type=%s, status=%s, assignedTo='%s'}", 
                           id, type, status, assignedAgentId);
    }
}