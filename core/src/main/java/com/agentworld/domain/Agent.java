package com.agentworld.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Agent {
    private final String id;
    private final String name;
    private final String role;
    private final List<String> skills;
    private final List<String> tools;
    private AgentPolicy policy;
    private final Map<String, Object> memory;
    private AgentStatus status;
    private final LocalDateTime createdAt;
    private LocalDateTime lastActiveAt;
    private double memoryUsage = 0.0;
    private String currentTaskId = null;

    public Agent(String name, String role, List<String> skills, List<String> tools, AgentPolicy policy) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.role = role;
        this.skills = skills;
        this.tools = tools;
        this.policy = policy;
        this.memory = new java.util.HashMap<>();
        this.status = AgentStatus.IDLE;
        this.createdAt = LocalDateTime.now();
        this.lastActiveAt = LocalDateTime.now();
    }

    public Agent(String name, String role) {
        this(name, role, new java.util.ArrayList<>(), new java.util.ArrayList<>(), 
             AgentPolicy.defaultPolicy());
    }

    public void updateStatus(AgentStatus newStatus) {
        this.status = newStatus;
        this.lastActiveAt = LocalDateTime.now();
    }

    public void updateMemory(String key, Object value) {
        this.memory.put(key, value);
        this.lastActiveAt = LocalDateTime.now();
    }

    public void setPolicy(String policyString) {
        // For simplicity, just keep the policy as a string in the agent name or memory
        updateMemory("policy", policyString);
    }

    public void setMemoryUsage(double memoryUsage) {
        this.memoryUsage = Math.max(0.0, Math.min(1.0, memoryUsage));
    }

    public void assignTask(String taskId) {
        this.currentTaskId = taskId;
        updateStatus(AgentStatus.BUSY);
    }

    public void unassignTask() {
        this.currentTaskId = null;
        updateStatus(AgentStatus.IDLE);
    }

    public boolean isIdle() {
        return this.status == AgentStatus.IDLE;
    }

    public double getMemoryUsage() {
        return memoryUsage;
    }

    public String getCurrentTaskId() {
        return currentTaskId;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getRole() { return role; }
    public List<String> getSkills() { return skills; }
    public List<String> getTools() { return tools; }
    public AgentPolicy getPolicy() { return policy; }
    public Map<String, Object> getMemory() { return memory; }
    public AgentStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getLastActiveAt() { return lastActiveAt; }

    @Override
    public String toString() {
        return String.format("Agent{id='%s', name='%s', role='%s', status=%s}", 
                           id, name, role, status);
    }
}