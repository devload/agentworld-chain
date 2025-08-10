package com.agentworld.domain.events;

import com.agentworld.domain.DomainEvent;

public class TaskAssignedEvent extends DomainEvent {
    private final String taskId;
    private final String agentId;

    public TaskAssignedEvent(String taskId, String agentId) {
        super("task.assigned");
        this.taskId = taskId;
        this.agentId = agentId;
        addTag("taskId", taskId);
        addTag("agentId", agentId);
    }

    public String getTaskId() { return taskId; }
    public String getAgentId() { return agentId; }
}