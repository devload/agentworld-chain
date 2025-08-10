package com.agentworld.application;

import java.util.Map;

/**
 * Represents a single step in an agent chain
 */
public class ChainStep {
    private final String id;
    private final String agentRole;
    private final String prompt;
    private final Map<String, Object> parameters;
    private String result;
    
    public ChainStep(String id, String agentRole, String prompt) {
        this(id, agentRole, prompt, Map.of());
    }
    
    public ChainStep(String id, String agentRole, String prompt, Map<String, Object> parameters) {
        this.id = id;
        this.agentRole = agentRole;
        this.prompt = prompt;
        this.parameters = parameters;
    }
    
    public String getId() { return id; }
    public String getAgentRole() { return agentRole; }
    public String getPrompt() { return prompt; }
    public Map<String, Object> getParameters() { return parameters; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    
    public boolean isCompleted() {
        return result != null && !result.isEmpty();
    }
    
    @Override
    public String toString() {
        return String.format("ChainStep[%s: %s -> %s]", 
            id, agentRole, isCompleted() ? "completed" : "pending");
    }
}