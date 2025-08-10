package com.agentworld.domain.events;

import com.agentworld.domain.DomainEvent;

public class TaskCompletedEvent extends DomainEvent {
    private final String taskId;
    private final String agentId;
    private final String result;

    public TaskCompletedEvent(String taskId, String agentId, String result) {
        super("task.completed");
        this.taskId = taskId;
        this.agentId = agentId;
        this.result = result;
        addTag("taskId", taskId);
        addTag("agentId", agentId);
    }

    public String getTaskId() { return taskId; }
    public String getAgentId() { return agentId; }
    public String getResult() { return result; }
}