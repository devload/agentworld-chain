package com.agentworld.llm.ports;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * LLM 세션 컨텍스트
 */
public class LLMSession {
    private final String id;
    private final String systemPrompt;
    private final List<Message> messages;
    private final LocalDateTime createdAt;
    private LocalDateTime lastActivityAt;
    private int totalTokensUsed;
    private double totalCostUsd;
    
    public LLMSession(String systemPrompt) {
        this.id = UUID.randomUUID().toString();
        this.systemPrompt = systemPrompt;
        this.messages = new ArrayList<>();
        this.createdAt = LocalDateTime.now();
        this.lastActivityAt = LocalDateTime.now();
        this.totalTokensUsed = 0;
        this.totalCostUsd = 0.0;
    }
    
    public void addMessage(String role, String content) {
        messages.add(new Message(role, content));
        lastActivityAt = LocalDateTime.now();
    }
    
    public void updateUsage(int tokens, double cost) {
        this.totalTokensUsed += tokens;
        this.totalCostUsd += cost;
    }
    
    public String getId() { return id; }
    public String getSystemPrompt() { return systemPrompt; }
    public List<Message> getMessages() { return new ArrayList<>(messages); }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getLastActivityAt() { return lastActivityAt; }
    public int getTotalTokensUsed() { return totalTokensUsed; }
    public double getTotalCostUsd() { return totalCostUsd; }
    
    public static record Message(String role, String content) {}
}