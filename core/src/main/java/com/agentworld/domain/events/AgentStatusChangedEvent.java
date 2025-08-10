package com.agentworld.domain.events;

import com.agentworld.domain.AgentStatus;
import com.agentworld.domain.DomainEvent;

public class AgentStatusChangedEvent extends DomainEvent {
    private final String agentId;
    private final AgentStatus oldStatus;
    private final AgentStatus newStatus;

    public AgentStatusChangedEvent(String agentId, AgentStatus oldStatus, AgentStatus newStatus) {
        super("agent.status.changed");
        this.agentId = agentId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        addTag("agentId", agentId);
        addTag("oldStatus", oldStatus.toString());
        addTag("newStatus", newStatus.toString());
    }

    public String getAgentId() { return agentId; }
    public AgentStatus getOldStatus() { return oldStatus; }
    public AgentStatus getNewStatus() { return newStatus; }
}