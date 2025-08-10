package com.agentworld.application;

import com.agentworld.domain.Agent;
import com.agentworld.domain.Task;
import com.agentworld.domain.TaskType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Executes chains of agent interactions using Claude CLI
 */
public class ChainExecutor {
    private static final Logger logger = LoggerFactory.getLogger(ChainExecutor.class);
    
    private final Map<String, Agent> agentRegistry;
    private final String claudeCliPath;
    
    public ChainExecutor() {
        this(new HashMap<>(), "claude");
    }
    
    public ChainExecutor(Map<String, Agent> agentRegistry, String claudeCliPath) {
        this.agentRegistry = agentRegistry;
        this.claudeCliPath = claudeCliPath;
        initializeDefaultAgents();
    }
    
    private void initializeDefaultAgents() {
        // Register default agents if not present
        if (!agentRegistry.containsKey("analyzer")) {
            Agent analyzer = new Agent("Code Analyzer", "analyzer");
            analyzer.getSkills().add("code-review");
            analyzer.getSkills().add("bug-detection");
            analyzer.getSkills().add("security-analysis");
            agentRegistry.put("analyzer", analyzer);
        }
        
        if (!agentRegistry.containsKey("developer")) {
            Agent developer = new Agent("Code Developer", "developer");
            developer.getSkills().add("code-generation");
            developer.getSkills().add("refactoring");
            developer.getSkills().add("optimization");
            agentRegistry.put("developer", developer);
        }
        
        if (!agentRegistry.containsKey("architect")) {
            Agent architect = new Agent("Solution Architect", "architect");
            architect.getSkills().add("system-design");
            architect.getSkills().add("pattern-recommendation");
            architect.getSkills().add("architecture-review");
            agentRegistry.put("architect", architect);
        }
        
        if (!agentRegistry.containsKey("tester")) {
            Agent tester = new Agent("Test Engineer", "tester");
            tester.getSkills().add("test-generation");
            tester.getSkills().add("test-coverage");
            tester.getSkills().add("edge-case-detection");
            agentRegistry.put("tester", tester);
        }
    }
    
    public void registerAgent(Agent agent) {
        agentRegistry.put(agent.getRole(), agent);
        logger.info("Registered agent: {} with role: {}", agent.getName(), agent.getRole());
    }
    
    public CompletableFuture<Chain> execute(Chain chain) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                logger.info("Starting chain execution: {}", chain.getName());
                chain.start();
                
                // Execute each step sequentially
                for (ChainStep step : chain.getSteps()) {
                    logger.info("Executing step: {} with agent: {}", 
                        step.getId(), step.getAgentRole());
                    
                    // Get the agent for this step
                    Agent agent = agentRegistry.get(step.getAgentRole());
                    if (agent == null) {
                        throw new IllegalStateException(
                            "No agent found for role: " + step.getAgentRole());
                    }
                    
                    // Build prompt with context from previous steps
                    String fullPrompt = chain.buildPromptWithContext(step);
                    
                    // Execute via Claude CLI
                    String result = executeWithClaude(agent, fullPrompt);
                    
                    // Store result
                    step.setResult(result);
                    logger.info("Step {} completed", step.getId());
                    
                    // Small delay between steps to respect rate limits
                    Thread.sleep(2000);
                }
                
                chain.complete();
                logger.info("Chain {} completed successfully", chain.getName());
                return chain;
                
            } catch (Exception e) {
                logger.error("Chain execution failed", e);
                chain.fail(e.getMessage());
                throw new RuntimeException("Chain execution failed", e);
            }
        });
    }
    
    private String executeWithClaude(Agent agent, String prompt) throws Exception {
        Path requestFile = null;
        Path responseFile = null;
        
        try {
            // Create temp files
            requestFile = Files.createTempFile("chain_request_", ".md");
            responseFile = Files.createTempFile("chain_response_", ".md");
            
            // Write request
            Files.writeString(requestFile, formatAgentRequest(agent, prompt));
            
            // Build system prompt for the agent's role
            String systemPrompt = buildSystemPrompt(agent);
            
            // Execute Claude CLI
            String command = String.format(
                "cat %s | %s -p \"%s\" > %s",
                requestFile.toString(),
                claudeCliPath,
                escapeShellArg(systemPrompt),
                responseFile.toString()
            );
            
            logger.debug("Executing command: {}", command);
            
            ProcessBuilder pb = new ProcessBuilder("sh", "-c", command);
            Process process = pb.start();
            
            // Capture any errors
            StringBuilder errorOutput = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getErrorStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    errorOutput.append(line).append("\n");
                }
            }
            
            boolean finished = process.waitFor(60, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new RuntimeException("Claude CLI timeout");
            }
            
            if (process.exitValue() != 0) {
                throw new RuntimeException("Claude CLI failed: " + errorOutput.toString());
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
        StringBuilder sb = new StringBuilder();
        sb.append("# Agent Task Request\n\n");
        sb.append("## Agent Information\n");
        sb.append("- Name: ").append(agent.getName()).append("\n");
        sb.append("- Role: ").append(agent.getRole()).append("\n");
        sb.append("- Skills: ").append(String.join(", ", agent.getSkills())).append("\n\n");
        sb.append("## Task\n");
        sb.append(prompt).append("\n");
        return sb.toString();
    }
    
    private String buildSystemPrompt(Agent agent) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are ").append(agent.getName());
        sb.append(", a specialized AI agent with the role of ").append(agent.getRole()).append(". ");
        sb.append("Your expertise includes: ").append(String.join(", ", agent.getSkills())).append(". ");
        sb.append("Analyze the context from previous steps and complete your assigned task. ");
        sb.append("Be specific, actionable, and build upon the work of previous agents.");
        return sb.toString();
    }
    
    private String escapeShellArg(String arg) {
        return arg.replace("\"", "\\\"")
                  .replace("$", "\\$")
                  .replace("`", "\\`")
                  .replace("\\", "\\\\");
    }
    
    // Factory methods for common chains
    public static Chain createCodeReviewChain(String code) {
        Chain chain = new Chain("Code Review Chain");
        
        // Step 1: Analyzer reviews the code
        chain.addStep("analyzer", 
            "Analyze the following code for potential issues, bugs, and improvements:\n\n" + code);
        
        // Step 2: Architect suggests design improvements
        chain.addStep("architect",
            "Based on the analysis above, suggest architectural improvements and design patterns that could be applied.");
        
        // Step 3: Developer provides refactored code
        chain.addStep("developer",
            "Based on the analysis and architectural suggestions above, provide a refactored version of the code.");
        
        // Step 4: Tester creates test cases
        chain.addStep("tester",
            "Based on the refactored code above, create comprehensive unit tests.");
        
        return chain;
    }
    
    public static Chain createFeatureImplementationChain(String requirements) {
        Chain chain = new Chain("Feature Implementation Chain");
        
        // Step 1: Architect designs the solution
        chain.addStep("architect",
            "Design a solution architecture for the following requirements:\n\n" + requirements);
        
        // Step 2: Developer implements the feature
        chain.addStep("developer",
            "Based on the architecture above, implement the feature with clean, maintainable code.");
        
        // Step 3: Analyzer reviews the implementation
        chain.addStep("analyzer",
            "Review the implementation above for correctness, efficiency, and best practices.");
        
        // Step 4: Tester creates tests
        chain.addStep("tester",
            "Create comprehensive tests for the implementation above, including edge cases.");
        
        return chain;
    }
}