package com.agentworld.storage.entities;

import com.agentworld.domain.Agent;
import com.agentworld.domain.AgentPolicy;
import com.agentworld.domain.AgentStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "agents")
public class AgentEntity {
    
    @Id
    private String id;
    
    @Column(nullable = false)
    private String name;
    
    @Column(nullable = false)
    private String role;
    
    @Column(columnDefinition = "TEXT")
    private String skills;
    
    @Column(columnDefinition = "TEXT")
    private String tools;
    
    // Policy fields
    @Column(name = "model_name", nullable = false)
    private String modelName;
    
    @Column(name = "max_concurrency", nullable = false)
    private Integer maxConcurrency;
    
    @Column(name = "budget_usd", nullable = false, precision = 19, scale = 4)
    private BigDecimal budgetUsd;
    
    @Column(name = "max_tokens", nullable = false)
    private Integer maxTokens;
    
    @Column(name = "enable_caching", nullable = false)
    private Boolean enableCaching;
    
    @Column(name = "retry_attempts", nullable = false)
    private Integer retryAttempts;
    
    @Column(columnDefinition = "TEXT")
    private String memory;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AgentStatus status;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "last_active_at", nullable = false)
    private LocalDateTime lastActiveAt;
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    protected AgentEntity() {}
    
    public AgentEntity(Agent agent) {
        this.id = agent.getId();
        this.name = agent.getName();
        this.role = agent.getRole();
        this.skills = serializeList(agent.getSkills());
        this.tools = serializeList(agent.getTools());
        
        AgentPolicy policy = agent.getPolicy();
        this.modelName = policy.modelName();
        this.maxConcurrency = policy.maxConcurrency();
        this.budgetUsd = policy.budgetUsd();
        this.maxTokens = policy.maxTokensPerRequest();
        this.enableCaching = policy.enableCaching();
        this.retryAttempts = policy.retryAttempts();
        
        this.memory = serializeMap(agent.getMemory());
        this.status = agent.getStatus();
        this.createdAt = agent.getCreatedAt();
        this.lastActiveAt = agent.getLastActiveAt();
    }
    
    public Agent toDomainObject() {
        AgentPolicy policy = new AgentPolicy(
            modelName, maxConcurrency, budgetUsd, 
            maxTokens, enableCaching, retryAttempts
        );
        
        Agent agent = new Agent(name, role, deserializeList(skills), 
                               deserializeList(tools), policy);
        
        // Use reflection to set private fields (for reconstruction from storage)
        try {
            var idField = Agent.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(agent, id);
            
            var statusField = Agent.class.getDeclaredField("status");
            statusField.setAccessible(true);
            statusField.set(agent, status);
            
            var createdAtField = Agent.class.getDeclaredField("createdAt");
            createdAtField.setAccessible(true);
            createdAtField.set(agent, createdAt);
            
            var lastActiveAtField = Agent.class.getDeclaredField("lastActiveAt");
            lastActiveAtField.setAccessible(true);
            lastActiveAtField.set(agent, lastActiveAt);
            
            var memoryField = Agent.class.getDeclaredField("memory");
            memoryField.setAccessible(true);
            Map<String, Object> memoryMap = deserializeMap(memory);
            memoryMap.forEach(agent::updateMemory);
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to reconstruct Agent from storage", e);
        }
        
        return agent;
    }
    
    private String serializeList(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize list", e);
        }
    }
    
    private List<String> deserializeList(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize list", e);
        }
    }
    
    private String serializeMap(Map<String, Object> map) {
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize map", e);
        }
    }
    
    private Map<String, Object> deserializeMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize map", e);
        }
    }
    
    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    
    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }
    
    public String getTools() { return tools; }
    public void setTools(String tools) { this.tools = tools; }
    
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    
    public Integer getMaxConcurrency() { return maxConcurrency; }
    public void setMaxConcurrency(Integer maxConcurrency) { this.maxConcurrency = maxConcurrency; }
    
    public BigDecimal getBudgetUsd() { return budgetUsd; }
    public void setBudgetUsd(BigDecimal budgetUsd) { this.budgetUsd = budgetUsd; }
    
    public Integer getMaxTokens() { return maxTokens; }
    public void setMaxTokens(Integer maxTokens) { this.maxTokens = maxTokens; }
    
    public Boolean getEnableCaching() { return enableCaching; }
    public void setEnableCaching(Boolean enableCaching) { this.enableCaching = enableCaching; }
    
    public Integer getRetryAttempts() { return retryAttempts; }
    public void setRetryAttempts(Integer retryAttempts) { this.retryAttempts = retryAttempts; }
    
    public String getMemory() { return memory; }
    public void setMemory(String memory) { this.memory = memory; }
    
    public AgentStatus getStatus() { return status; }
    public void setStatus(AgentStatus status) { this.status = status; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getLastActiveAt() { return lastActiveAt; }
    public void setLastActiveAt(LocalDateTime lastActiveAt) { this.lastActiveAt = lastActiveAt; }
}