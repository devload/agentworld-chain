package com.agentworld.application;

import java.util.*;

/**
 * Represents a chain of agent interactions
 */
public class Chain {
    private final String id;
    private final String name;
    private final List<ChainStep> steps;
    private final Map<String, Object> context;
    private ChainStatus status;
    private long startTime;
    private long endTime;
    
    public enum ChainStatus {
        PENDING, RUNNING, COMPLETED, FAILED, CANCELLED
    }
    
    public Chain(String name) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.steps = new ArrayList<>();
        this.context = new HashMap<>();
        this.status = ChainStatus.PENDING;
    }
    
    public Chain addStep(ChainStep step) {
        steps.add(step);
        return this;
    }
    
    public Chain addStep(String agentRole, String prompt) {
        String stepId = String.format("step-%d", steps.size() + 1);
        steps.add(new ChainStep(stepId, agentRole, prompt));
        return this;
    }
    
    public Chain addStep(String agentRole, String prompt, Map<String, Object> parameters) {
        String stepId = String.format("step-%d", steps.size() + 1);
        steps.add(new ChainStep(stepId, agentRole, prompt, parameters));
        return this;
    }
    
    public void start() {
        this.status = ChainStatus.RUNNING;
        this.startTime = System.currentTimeMillis();
    }
    
    public void complete() {
        this.status = ChainStatus.COMPLETED;
        this.endTime = System.currentTimeMillis();
    }
    
    public void fail(String reason) {
        this.status = ChainStatus.FAILED;
        this.endTime = System.currentTimeMillis();
        this.context.put("failure_reason", reason);
    }
    
    public ChainStep getCurrentStep() {
        return steps.stream()
            .filter(step -> !step.isCompleted())
            .findFirst()
            .orElse(null);
    }
    
    public ChainStep getStep(int index) {
        if (index >= 0 && index < steps.size()) {
            return steps.get(index);
        }
        return null;
    }
    
    public boolean isCompleted() {
        return steps.stream().allMatch(ChainStep::isCompleted);
    }
    
    public void addContext(String key, Object value) {
        context.put(key, value);
    }
    
    public Object getContext(String key) {
        return context.get(key);
    }
    
    public String buildPromptWithContext(ChainStep step) {
        StringBuilder prompt = new StringBuilder();
        
        // Add previous steps' results as context
        prompt.append("## Chain Context\n\n");
        
        for (int i = 0; i < steps.indexOf(step); i++) {
            ChainStep prevStep = steps.get(i);
            if (prevStep.isCompleted()) {
                prompt.append(String.format("### %s (Role: %s)\n", 
                    prevStep.getId(), prevStep.getAgentRole()));
                prompt.append("Result:\n");
                prompt.append(prevStep.getResult()).append("\n\n");
            }
        }
        
        // Add current step prompt
        prompt.append("## Current Task\n\n");
        prompt.append(step.getPrompt()).append("\n");
        
        // Add any additional context
        if (!context.isEmpty()) {
            prompt.append("\n## Additional Context\n");
            context.forEach((key, value) -> {
                prompt.append(String.format("- %s: %s\n", key, value));
            });
        }
        
        return prompt.toString();
    }
    
    // Getters
    public String getId() { return id; }
    public String getName() { return name; }
    public List<ChainStep> getSteps() { return Collections.unmodifiableList(steps); }
    public Map<String, Object> getContext() { return Collections.unmodifiableMap(context); }
    public ChainStatus getStatus() { return status; }
    public long getExecutionTime() { 
        if (endTime > 0) {
            return endTime - startTime;
        }
        return System.currentTimeMillis() - startTime;
    }
    
    @Override
    public String toString() {
        return String.format("Chain[%s: %s, steps=%d, status=%s]", 
            id, name, steps.size(), status);
    }
}