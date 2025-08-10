package com.agentworld.application;

import java.util.List;
import java.util.Map;

/**
 * Configuration for a chain loaded from YAML/JSON
 */
public class ChainConfig {
    
    private String name;
    private String description;
    private Map<String, Object> context;
    private List<StepConfig> steps;
    
    public static class StepConfig {
        private String id;
        private String type; // "agent", "loop", "condition", "parallel"
        private String agent; // for agent type
        private String prompt;
        private Map<String, Object> parameters;
        
        // For loop type
        private Integer iterations;
        private String until; // condition to stop
        private List<StepConfig> loopSteps;
        
        // For condition type
        private String condition;
        private List<StepConfig> thenSteps;
        private List<StepConfig> elseSteps;
        
        // For parallel type
        private List<StepConfig> parallelSteps;
        private String mergeStrategy; // "concat", "first", "vote"
        
        // Reference to previous steps
        private String dependsOn;
        private String inputFrom;
        
        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        
        public String getAgent() { return agent; }
        public void setAgent(String agent) { this.agent = agent; }
        
        public String getPrompt() { return prompt; }
        public void setPrompt(String prompt) { this.prompt = prompt; }
        
        public Map<String, Object> getParameters() { return parameters; }
        public void setParameters(Map<String, Object> parameters) { this.parameters = parameters; }
        
        public Integer getIterations() { return iterations; }
        public void setIterations(Integer iterations) { this.iterations = iterations; }
        
        public String getUntil() { return until; }
        public void setUntil(String until) { this.until = until; }
        
        public List<StepConfig> getLoopSteps() { return loopSteps; }
        public void setLoopSteps(List<StepConfig> loopSteps) { this.loopSteps = loopSteps; }
        
        public String getCondition() { return condition; }
        public void setCondition(String condition) { this.condition = condition; }
        
        public List<StepConfig> getThenSteps() { return thenSteps; }
        public void setThenSteps(List<StepConfig> thenSteps) { this.thenSteps = thenSteps; }
        
        public List<StepConfig> getElseSteps() { return elseSteps; }
        public void setElseSteps(List<StepConfig> elseSteps) { this.elseSteps = elseSteps; }
        
        public List<StepConfig> getParallelSteps() { return parallelSteps; }
        public void setParallelSteps(List<StepConfig> parallelSteps) { this.parallelSteps = parallelSteps; }
        
        public String getMergeStrategy() { return mergeStrategy; }
        public void setMergeStrategy(String mergeStrategy) { this.mergeStrategy = mergeStrategy; }
        
        public String getDependsOn() { return dependsOn; }
        public void setDependsOn(String dependsOn) { this.dependsOn = dependsOn; }
        
        public String getInputFrom() { return inputFrom; }
        public void setInputFrom(String inputFrom) { this.inputFrom = inputFrom; }
    }
    
    // Getters and setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public Map<String, Object> getContext() { return context; }
    public void setContext(Map<String, Object> context) { this.context = context; }
    
    public List<StepConfig> getSteps() { return steps; }
    public void setSteps(List<StepConfig> steps) { this.steps = steps; }
}