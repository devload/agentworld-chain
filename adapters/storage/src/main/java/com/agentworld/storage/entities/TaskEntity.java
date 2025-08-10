package com.agentworld.storage.entities;

import com.agentworld.domain.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "tasks")
public class TaskEntity {
    
    @Id
    private String id;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskType type;
    
    @Column(columnDefinition = "TEXT")
    private String input;
    
    @Column(columnDefinition = "TEXT", nullable = false)
    private String goal;
    
    @Column(columnDefinition = "TEXT")
    private String constraints;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskPriority priority;
    
    @Column(nullable = false)
    private LocalDateTime deadline;
    
    @Column(name = "owner_id", nullable = false)
    private String ownerId;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;
    
    @Column(name = "assigned_agent_id")
    private String assignedAgentId;
    
    @Column(columnDefinition = "TEXT")
    private String context;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @Column(columnDefinition = "TEXT")
    private String result;
    
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    protected TaskEntity() {}
    
    public TaskEntity(Task task) {
        this.id = task.getId();
        this.type = task.getType();
        this.input = task.getInput();
        this.goal = task.getGoal();
        this.constraints = serializeList(task.getConstraints());
        this.priority = task.getPriority();
        this.deadline = task.getDeadline();
        this.ownerId = task.getOwnerId();
        this.status = task.getStatus();
        this.assignedAgentId = task.getAssignedAgentId();
        this.context = serializeMap(task.getContext());
        this.createdAt = task.getCreatedAt();
        this.updatedAt = task.getUpdatedAt();
        this.result = task.getResult();
        this.errorMessage = task.getErrorMessage();
    }
    
    public Task toDomainObject() {
        Task task = new Task(type, input, goal, deserializeList(constraints), 
                           priority, deadline, ownerId);
        
        // Use reflection to set private fields
        try {
            var idField = Task.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(task, id);
            
            var statusField = Task.class.getDeclaredField("status");
            statusField.setAccessible(true);
            statusField.set(task, status);
            
            if (assignedAgentId != null) {
                var assignedAgentField = Task.class.getDeclaredField("assignedAgentId");
                assignedAgentField.setAccessible(true);
                assignedAgentField.set(task, assignedAgentId);
            }
            
            var contextField = Task.class.getDeclaredField("context");
            contextField.setAccessible(true);
            Map<String, Object> contextMap = deserializeMap(context);
            contextField.set(task, contextMap);
            
            var createdAtField = Task.class.getDeclaredField("createdAt");
            createdAtField.setAccessible(true);
            createdAtField.set(task, createdAt);
            
            var updatedAtField = Task.class.getDeclaredField("updatedAt");
            updatedAtField.setAccessible(true);
            updatedAtField.set(task, updatedAt);
            
            if (result != null) {
                var resultField = Task.class.getDeclaredField("result");
                resultField.setAccessible(true);
                resultField.set(task, result);
            }
            
            if (errorMessage != null) {
                var errorField = Task.class.getDeclaredField("errorMessage");
                errorField.setAccessible(true);
                errorField.set(task, errorMessage);
            }
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to reconstruct Task from storage", e);
        }
        
        return task;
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
    
    public TaskType getType() { return type; }
    public void setType(TaskType type) { this.type = type; }
    
    public String getInput() { return input; }
    public void setInput(String input) { this.input = input; }
    
    public String getGoal() { return goal; }
    public void setGoal(String goal) { this.goal = goal; }
    
    public String getConstraints() { return constraints; }
    public void setConstraints(String constraints) { this.constraints = constraints; }
    
    public TaskPriority getPriority() { return priority; }
    public void setPriority(TaskPriority priority) { this.priority = priority; }
    
    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }
    
    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }
    
    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }
    
    public String getAssignedAgentId() { return assignedAgentId; }
    public void setAssignedAgentId(String assignedAgentId) { this.assignedAgentId = assignedAgentId; }
    
    public String getContext() { return context; }
    public void setContext(String context) { this.context = context; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}