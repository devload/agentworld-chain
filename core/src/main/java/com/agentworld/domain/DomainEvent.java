package com.agentworld.domain;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public abstract class DomainEvent {
    private final String id;
    private final String type;
    private final LocalDateTime timestamp;
    private final String correlationId;
    private final Map<String, String> tags;

    protected DomainEvent(String type) {
        this(type, UUID.randomUUID().toString());
    }

    protected DomainEvent(String type, String correlationId) {
        this.id = UUID.randomUUID().toString();
        this.type = type;
        this.timestamp = LocalDateTime.now();
        this.correlationId = correlationId;
        this.tags = new java.util.HashMap<>();
    }

    public void addTag(String key, String value) {
        this.tags.put(key, value);
    }

    public String getId() { return id; }
    public String getType() { return type; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getCorrelationId() { return correlationId; }
    public Map<String, String> getTags() { return tags; }

    @Override
    public String toString() {
        return String.format("DomainEvent{id='%s', type='%s', timestamp=%s}", 
                           id, type, timestamp);
    }
}