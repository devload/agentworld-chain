package com.agentworld.domain;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public class Message {
    private final String id;
    private final String fromId;
    private final String toId;
    private final MessageChannel channel;
    private final MessageKind kind;
    private final Object payload;
    private final CostInfo cost;
    private final LocalDateTime timestamp;
    private final String correlationId;
    private final Map<String, String> tags;
    private MessageStatus status;

    public Message(String fromId, String toId, MessageChannel channel, 
                   MessageKind kind, Object payload, CostInfo cost) {
        this.id = UUID.randomUUID().toString();
        this.fromId = fromId;
        this.toId = toId;
        this.channel = channel;
        this.kind = kind;
        this.payload = payload;
        this.cost = cost;
        this.timestamp = LocalDateTime.now();
        this.correlationId = UUID.randomUUID().toString();
        this.tags = new java.util.HashMap<>();
        this.status = MessageStatus.PENDING;
    }

    public Message(String fromId, String toId, MessageChannel channel, 
                   MessageKind kind, Object payload, CostInfo cost, String correlationId) {
        this.id = UUID.randomUUID().toString();
        this.fromId = fromId;
        this.toId = toId;
        this.channel = channel;
        this.kind = kind;
        this.payload = payload;
        this.cost = cost;
        this.timestamp = LocalDateTime.now();
        this.correlationId = correlationId;
        this.tags = new java.util.HashMap<>();
        this.status = MessageStatus.PENDING;
    }

    public void deliver() {
        this.status = MessageStatus.DELIVERED;
    }

    public void fail() {
        this.status = MessageStatus.FAILED;
    }

    public void addTag(String key, String value) {
        this.tags.put(key, value);
    }

    public String getId() { return id; }
    public String getFromId() { return fromId; }
    public String getToId() { return toId; }
    public MessageChannel getChannel() { return channel; }
    public MessageKind getKind() { return kind; }
    public Object getPayload() { return payload; }
    public CostInfo getCost() { return cost; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getCorrelationId() { return correlationId; }
    public Map<String, String> getTags() { return tags; }
    public MessageStatus getStatus() { return status; }

    @Override
    public String toString() {
        return String.format("Message{id='%s', from='%s', to='%s', kind=%s, status=%s}", 
                           id, fromId, toId, kind, status);
    }
}