package com.agentworld.domain.events;

import com.agentworld.domain.DomainEvent;
import com.agentworld.domain.Task;

public class TaskCreatedEvent extends DomainEvent {
    private final Task task;

    public TaskCreatedEvent(Task task) {
        super("task.created");
        this.task = task;
        addTag("taskId", task.getId());
        addTag("taskType", task.getType().toString());
        addTag("priority", task.getPriority().toString());
    }

    public Task getTask() {
        return task;
    }
}