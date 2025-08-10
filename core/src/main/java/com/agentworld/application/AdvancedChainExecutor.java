package com.agentworld.application;

import com.agentworld.domain.Agent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Advanced chain executor that supports loops, conditions, and parallel execution
 */
public class AdvancedChainExecutor {
    private static final Logger logger = LoggerFactory.getLogger(AdvancedChainExecutor.class);
    
    private final Map<String, Agent> agentRegistry;
    private final Map<String, String> stepResults;
    private final String claudeCliPath;
    private final ObjectMapper yamlMapper;
    private final ObjectMapper jsonMapper;
    private ExecutionVisualizer visualizer;
    
    public AdvancedChainExecutor() {
        this(new HashMap<>(), "claude");
    }
    
    public AdvancedChainExecutor(Map<String, Agent> agentRegistry, String claudeCliPath) {
        this.agentRegistry = agentRegistry;
        this.stepResults = new ConcurrentHashMap<>();
        this.claudeCliPath = claudeCliPath;
        this.yamlMapper = new ObjectMapper(new YAMLFactory());
        this.jsonMapper = new ObjectMapper();
        initializeDefaultAgents();
    }
    
    private void initializeDefaultAgents() {
        // Register default agents
        registerAgent("architect", "Solution Architect", 
            Arrays.asList("system-design", "architecture-review", "pattern-recommendation"));
        registerAgent("developer", "Software Developer",
            Arrays.asList("code-generation", "refactoring", "optimization"));
        registerAgent("analyzer", "Code Analyzer",
            Arrays.asList("code-review", "bug-detection", "security-analysis"));
        registerAgent("tester", "Test Engineer",
            Arrays.asList("test-generation", "test-coverage", "edge-case-detection"));
        registerAgent("reviewer", "Quality Reviewer",
            Arrays.asList("quality-check", "best-practices", "improvement-suggestions"));
        registerAgent("documenter", "Documentation Writer",
            Arrays.asList("documentation", "api-docs", "user-guides"));
    }
    
    private void registerAgent(String role, String name, List<String> skills) {
        if (!agentRegistry.containsKey(role)) {
            Agent agent = new Agent(name, role);
            agent.getSkills().addAll(skills);
            agentRegistry.put(role, agent);
        }
    }
    
    /**
     * Load and execute a chain from a configuration file
     */
    public CompletableFuture<Map<String, String>> executeFromFile(String configFile) {
        return executeFromFile(configFile, false);
    }
    
    /**
     * Load and execute a chain from a configuration file with optional visualization
     */
    public CompletableFuture<Map<String, String>> executeFromFile(String configFile, boolean enableVisualization) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                ChainConfig config = loadConfig(configFile);
                logger.info("Loaded chain configuration: {}", config.getName());
                
                // Initialize visualizer if enabled
                if (enableVisualization) {
                    visualizer = new ExecutionVisualizer(config.getName());
                    visualizer.recordChainStart(config.getName());
                }
                
                // Initialize context with config context
                Map<String, Object> context = new HashMap<>();
                if (config.getContext() != null) {
                    context.putAll(config.getContext());
                }
                
                // Execute steps
                executeSteps(config.getSteps(), context);
                
                // Record chain completion
                if (visualizer != null) {
                    visualizer.recordChainEnd();
                }
                
                logger.info("Chain {} completed successfully", config.getName());
                return new HashMap<>(stepResults);
                
            } catch (Exception e) {
                if (visualizer != null) {
                    visualizer.recordError(null, e.getMessage());
                }
                logger.error("Chain execution failed", e);
                throw new RuntimeException("Chain execution failed", e);
            }
        });
    }
    
    /**
     * Get the execution visualizer (if available)
     */
    public ExecutionVisualizer getVisualizer() {
        return visualizer;
    }
    
    /**
     * Load configuration from YAML or JSON file
     */
    private ChainConfig loadConfig(String configFile) throws Exception {
        File file = new File(configFile);
        if (!file.exists()) {
            throw new IllegalArgumentException("Configuration file not found: " + configFile);
        }
        
        if (configFile.endsWith(".yaml") || configFile.endsWith(".yml")) {
            return yamlMapper.readValue(file, ChainConfig.class);
        } else if (configFile.endsWith(".json")) {
            return jsonMapper.readValue(file, ChainConfig.class);
        } else {
            throw new IllegalArgumentException("Unsupported file format. Use .yaml, .yml, or .json");
        }
    }
    
    /**
     * Execute a list of steps
     */
    private void executeSteps(List<ChainConfig.StepConfig> steps, Map<String, Object> context) throws Exception {
        for (ChainConfig.StepConfig step : steps) {
            executeStep(step, context);
        }
    }
    
    /**
     * Execute a single step based on its type
     */
    private void executeStep(ChainConfig.StepConfig step, Map<String, Object> context) throws Exception {
        logger.info("Executing step: {} (type: {})", step.getId(), step.getType());
        
        // Check dependencies
        if (step.getDependsOn() != null && !stepResults.containsKey(step.getDependsOn())) {
            logger.warn("Dependency not met for step {}: {} not found", step.getId(), step.getDependsOn());
            return;
        }
        
        switch (step.getType()) {
            case "agent":
                executeAgentStep(step, context);
                break;
            case "loop":
                executeLoopStep(step, context);
                break;
            case "condition":
                executeConditionStep(step, context);
                break;
            case "parallel":
                executeParallelStep(step, context);
                break;
            default:
                logger.warn("Unknown step type: {}", step.getType());
        }
        
        // Small delay between steps to respect rate limits
        Thread.sleep(2000);
    }
    
    /**
     * Execute an agent step
     */
    private void executeAgentStep(ChainConfig.StepConfig step, Map<String, Object> context) throws Exception {
        Agent agent = agentRegistry.get(step.getAgent());
        if (agent == null) {
            throw new IllegalStateException("Agent not found: " + step.getAgent());
        }
        
        // Record step start
        if (visualizer != null) {
            visualizer.recordStepStart(step.getId(), "agent", step.getAgent());
        }
        
        // Build prompt with context and previous results
        String prompt = buildPrompt(step, context);
        
        // Record request
        if (visualizer != null) {
            visualizer.recordRequest(step.getId(), prompt);
        }
        
        // Execute with Claude CLI
        String result = executeWithClaude(agent, prompt);
        
        // Record response
        if (visualizer != null) {
            visualizer.recordResponse(step.getId(), result);
            visualizer.recordStepEnd(step.getId(), true);
        }
        
        // Store result
        stepResults.put(step.getId(), result);
        context.put(step.getId() + "_result", result);
        
        logger.info("Agent step {} completed", step.getId());
    }
    
    /**
     * Execute a loop step
     */
    private void executeLoopStep(ChainConfig.StepConfig step, Map<String, Object> context) throws Exception {
        int iterations = step.getIterations() != null ? step.getIterations() : 3;
        String untilCondition = step.getUntil();
        
        // Record loop start
        if (visualizer != null) {
            visualizer.recordStepStart(step.getId(), "loop", null);
        }
        
        for (int i = 0; i < iterations; i++) {
            logger.info("Loop iteration {} of {}", i + 1, iterations);
            context.put("loop_iteration", i + 1);
            
            // Record loop iteration
            if (visualizer != null) {
                visualizer.recordLoopIteration(step.getId(), i + 1, iterations);
            }
            
            // Execute loop steps
            executeSteps(step.getLoopSteps(), context);
            
            // Check until condition
            if (untilCondition != null) {
                boolean shouldStop = evaluateCondition(untilCondition, context);
                if (shouldStop) {
                    logger.info("Loop terminated by condition: {}", untilCondition);
                    break;
                }
            }
        }
        
        // Record loop end
        if (visualizer != null) {
            visualizer.recordStepEnd(step.getId(), true);
        }
    }
    
    /**
     * Execute a conditional step
     */
    private void executeConditionStep(ChainConfig.StepConfig step, Map<String, Object> context) throws Exception {
        // Record condition start
        if (visualizer != null) {
            visualizer.recordStepStart(step.getId(), "condition", null);
        }
        
        boolean conditionMet = evaluateCondition(step.getCondition(), context);
        
        // Record condition evaluation
        if (visualizer != null) {
            visualizer.recordConditionEvaluation(step.getId(), step.getCondition(), conditionMet);
        }
        
        if (conditionMet) {
            logger.info("Condition met: {}, executing then branch", step.getCondition());
            if (step.getThenSteps() != null) {
                executeSteps(step.getThenSteps(), context);
            }
        } else {
            logger.info("Condition not met: {}, executing else branch", step.getCondition());
            if (step.getElseSteps() != null) {
                executeSteps(step.getElseSteps(), context);
            }
        }
        
        // Record condition end
        if (visualizer != null) {
            visualizer.recordStepEnd(step.getId(), true);
        }
    }
    
    /**
     * Execute parallel steps
     */
    private void executeParallelStep(ChainConfig.StepConfig step, Map<String, Object> context) throws Exception {
        // Record parallel start
        if (visualizer != null) {
            visualizer.recordStepStart(step.getId(), "parallel", null);
            visualizer.recordParallelFork(step.getId(), step.getParallelSteps().size());
        }
        
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        
        for (ChainConfig.StepConfig parallelStep : step.getParallelSteps()) {
            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                try {
                    executeStep(parallelStep, new HashMap<>(context));
                } catch (Exception e) {
                    logger.error("Parallel step failed: {}", parallelStep.getId(), e);
                    if (visualizer != null) {
                        visualizer.recordError(parallelStep.getId(), e.getMessage());
                    }
                }
            });
            futures.add(future);
        }
        
        // Wait for all parallel steps to complete
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).get(5, TimeUnit.MINUTES);
        
        // Record parallel join
        if (visualizer != null) {
            visualizer.recordParallelJoin(step.getId());
            visualizer.recordStepEnd(step.getId(), true);
        }
        
        // Merge results based on strategy
        mergeParallelResults(step, context);
    }
    
    /**
     * Build prompt with context and variable substitution
     */
    private String buildPrompt(ChainConfig.StepConfig step, Map<String, Object> context) {
        String prompt = step.getPrompt();
        
        // Add input from previous step if specified
        if (step.getInputFrom() != null) {
            String previousResult = stepResults.get(step.getInputFrom());
            if (previousResult != null) {
                prompt = "## Previous Step Result\n" + previousResult + "\n\n## Current Task\n" + prompt;
            }
        }
        
        // Replace variables in prompt (e.g., ${variable_name})
        Pattern pattern = Pattern.compile("\\$\\{([^}]+)\\}");
        Matcher matcher = pattern.matcher(prompt);
        StringBuffer sb = new StringBuffer();
        
        while (matcher.find()) {
            String varName = matcher.group(1);
            Object value = context.get(varName);
            if (value == null) {
                value = stepResults.get(varName);
            }
            matcher.appendReplacement(sb, value != null ? value.toString() : "");
        }
        matcher.appendTail(sb);
        
        return sb.toString();
    }
    
    /**
     * Evaluate a condition expression
     */
    private boolean evaluateCondition(String condition, Map<String, Object> context) {
        // Simple condition evaluation
        // Format: "variable operator value" e.g., "quality_score > 8"
        String[] parts = condition.split("\\s+");
        if (parts.length != 3) {
            return false;
        }
        
        String varName = parts[0];
        String operator = parts[1];
        String expectedValue = parts[2];
        
        Object actualValue = context.get(varName);
        if (actualValue == null) {
            actualValue = stepResults.get(varName);
        }
        
        if (actualValue == null) {
            return false;
        }
        
        String actualStr = actualValue.toString();
        
        switch (operator) {
            case "==":
            case "equals":
                return actualStr.equals(expectedValue);
            case "!=":
                return !actualStr.equals(expectedValue);
            case "contains":
                return actualStr.contains(expectedValue);
            case ">":
                try {
                    return Double.parseDouble(actualStr) > Double.parseDouble(expectedValue);
                } catch (NumberFormatException e) {
                    return actualStr.compareTo(expectedValue) > 0;
                }
            case "<":
                try {
                    return Double.parseDouble(actualStr) < Double.parseDouble(expectedValue);
                } catch (NumberFormatException e) {
                    return actualStr.compareTo(expectedValue) < 0;
                }
            default:
                return false;
        }
    }
    
    /**
     * Merge results from parallel execution
     */
    private void mergeParallelResults(ChainConfig.StepConfig step, Map<String, Object> context) {
        String strategy = step.getMergeStrategy() != null ? step.getMergeStrategy() : "concat";
        
        List<String> parallelResults = step.getParallelSteps().stream()
            .map(s -> stepResults.get(s.getId()))
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
        
        String mergedResult;
        switch (strategy) {
            case "first":
                mergedResult = parallelResults.isEmpty() ? "" : parallelResults.get(0);
                break;
            case "vote":
                // Simple voting - most common result
                Map<String, Long> counts = parallelResults.stream()
                    .collect(Collectors.groupingBy(r -> r, Collectors.counting()));
                mergedResult = counts.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("");
                break;
            case "concat":
            default:
                mergedResult = String.join("\n\n---\n\n", parallelResults);
                break;
        }
        
        stepResults.put(step.getId(), mergedResult);
        context.put(step.getId() + "_result", mergedResult);
    }
    
    /**
     * Execute with Claude CLI
     */
    private String executeWithClaude(Agent agent, String prompt) throws Exception {
        Path requestFile = null;
        Path responseFile = null;
        
        try {
            // Create temp files
            requestFile = Files.createTempFile("chain_request_", ".md");
            responseFile = Files.createTempFile("chain_response_", ".md");
            
            // Write request
            String requestContent = formatAgentRequest(agent, prompt);
            Files.writeString(requestFile, requestContent);
            
            // Build system prompt
            String systemPrompt = buildSystemPrompt(agent);
            
            // Execute Claude CLI
            String command = String.format(
                "cat %s | %s -p \"%s\" > %s",
                requestFile.toString(),
                claudeCliPath,
                escapeShellArg(systemPrompt),
                responseFile.toString()
            );
            
            ProcessBuilder pb = new ProcessBuilder("sh", "-c", command);
            Process process = pb.start();
            
            boolean finished = process.waitFor(60, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new RuntimeException("Claude CLI timeout");
            }
            
            if (process.exitValue() != 0) {
                StringBuilder error = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getErrorStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        error.append(line).append("\n");
                    }
                }
                throw new RuntimeException("Claude CLI failed: " + error.toString());
            }
            
            // Read response
            return Files.readString(responseFile);
            
        } finally {
            // Cleanup
            if (requestFile != null) Files.deleteIfExists(requestFile);
            if (responseFile != null) Files.deleteIfExists(responseFile);
        }
    }
    
    private String formatAgentRequest(Agent agent, String prompt) {
        return String.format("# Agent: %s\nRole: %s\n\n## Task\n%s", 
            agent.getName(), agent.getRole(), prompt);
    }
    
    private String buildSystemPrompt(Agent agent) {
        return String.format("You are %s with role: %s. Skills: %s. Complete the task effectively.",
            agent.getName(), agent.getRole(), String.join(", ", agent.getSkills()));
    }
    
    private String escapeShellArg(String arg) {
        return arg.replace("\"", "\\\"")
                  .replace("$", "\\$")
                  .replace("`", "\\`")
                  .replace("\\", "\\\\");
    }
}