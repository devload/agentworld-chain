package com.agentworld.application;

import com.agentworld.domain.Agent;
import com.agentworld.domain.Task;
import com.agentworld.domain.TaskType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class SimpleAgentOrchestrator implements AgentOrchestrator {
    
    private static final Logger logger = LoggerFactory.getLogger(SimpleAgentOrchestrator.class);
    
    @Override
    public CompletableFuture<Agent> assignBestAgent(Task task, List<Agent> availableAgents) {
        return CompletableFuture.supplyAsync(() -> {
            logger.info("Finding best agent for task: {} among {} available agents", 
                       task.getId(), availableAgents.size());
            
            if (availableAgents.isEmpty()) {
                throw new IllegalArgumentException("No available agents provided");
            }
            
            // Find the agent with the highest compatibility score
            Agent bestAgent = availableAgents.stream()
                .max(Comparator.comparingDouble(agent -> calculateAgentTaskCompatibility(agent, task)))
                .orElseThrow(() -> new IllegalStateException("Could not determine best agent"));
            
            logger.info("Selected agent {} for task {} with compatibility score: {}", 
                       bestAgent.getName(), task.getId(), 
                       calculateAgentTaskCompatibility(bestAgent, task));
            
            return bestAgent;
        });
    }
    
    @Override
    public CompletableFuture<String> executeTask(Task task, Agent agent) {
        return CompletableFuture.supplyAsync(() -> {
            logger.info("Executing task {} with agent {}", task.getId(), agent.getName());
            
            try {
                // Simulate task execution time based on task complexity
                int executionTimeMs = calculateExecutionTime(task);
                Thread.sleep(executionTimeMs);
                
                // Generate a realistic task result
                String result = generateTaskResult(task, agent);
                
                logger.info("Task {} completed by agent {} in {}ms", 
                           task.getId(), agent.getName(), executionTimeMs);
                
                return result;
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Task execution interrupted", e);
            }
        });
    }
    
    @Override
    public boolean isAgentAvailable(Agent agent) {
        // For now, simple check based on agent status
        return agent.isIdle() && agent.getMemoryUsage() < 0.8; // Less than 80% memory usage
    }
    
    @Override
    public double calculateAgentTaskCompatibility(Agent agent, Task task) {
        double baseScore = 0.5; // Base compatibility score
        
        // Factor 1: Agent availability (40% weight)
        double availabilityScore = isAgentAvailable(agent) ? 1.0 : 0.3;
        
        // Factor 2: Task type compatibility (30% weight) 
        double taskTypeScore = getTaskTypeCompatibility(agent, task.getType());
        
        // Factor 3: Agent memory usage (20% weight) - lower is better
        double memoryScore = 1.0 - agent.getMemoryUsage();
        
        // Factor 4: Agent policy compatibility (10% weight)
        double policyScore = getPolicyCompatibility(agent, task);
        
        double finalScore = (availabilityScore * 0.4) + 
                           (taskTypeScore * 0.3) + 
                           (memoryScore * 0.2) + 
                           (policyScore * 0.1);
        
        logger.debug("Agent {} compatibility for task {}: availability={}, taskType={}, memory={}, policy={}, final={}",
                    agent.getName(), task.getId(), availabilityScore, taskTypeScore, 
                    memoryScore, policyScore, finalScore);
        
        return Math.max(0.0, Math.min(1.0, finalScore)); // Clamp between 0 and 1
    }
    
    private double getTaskTypeCompatibility(Agent agent, TaskType taskType) {
        // Simulate agent specialization based on agent name or policy
        String agentName = agent.getName().toLowerCase();
        
        return switch (taskType) {
            case RESEARCH -> {
                if (agentName.contains("research") || agentName.contains("analyst")) {
                    yield 1.0;
                } else if (agentName.contains("general") || agentName.contains("assistant")) {
                    yield 0.7;
                } else {
                    yield 0.5;
                }
            }
            case WRITE -> {
                if (agentName.contains("writer") || agentName.contains("content")) {
                    yield 1.0;
                } else if (agentName.contains("general") || agentName.contains("assistant")) {
                    yield 0.7;
                } else {
                    yield 0.4;
                }
            }
            case CODE -> {
                if (agentName.contains("code") || agentName.contains("dev") || agentName.contains("engineer")) {
                    yield 1.0;
                } else if (agentName.contains("general") || agentName.contains("assistant")) {
                    yield 0.6;
                } else {
                    yield 0.3;
                }
            }
            case ANALYZE -> {
                if (agentName.contains("analyst") || agentName.contains("analyze")) {
                    yield 1.0;
                } else if (agentName.contains("research") || agentName.contains("general")) {
                    yield 0.8;
                } else {
                    yield 0.5;
                }
            }
            case REVIEW -> {
                if (agentName.contains("review") || agentName.contains("qa")) {
                    yield 1.0;
                } else if (agentName.contains("general") || agentName.contains("senior")) {
                    yield 0.7;
                } else {
                    yield 0.4;
                }
            }
            case TRANSLATE -> {
                if (agentName.contains("translate") || agentName.contains("language")) {
                    yield 1.0;
                } else if (agentName.contains("general") || agentName.contains("assistant")) {
                    yield 0.6;
                } else {
                    yield 0.3;
                }
            }
            case TEST -> {
                if (agentName.contains("test") || agentName.contains("qa") || agentName.contains("quality")) {
                    yield 1.0;
                } else if (agentName.contains("code") || agentName.contains("dev")) {
                    yield 0.8;
                } else {
                    yield 0.4;
                }
            }
            case DEPLOY -> {
                if (agentName.contains("deploy") || agentName.contains("devops") || agentName.contains("ops")) {
                    yield 1.0;
                } else if (agentName.contains("engineer") || agentName.contains("dev")) {
                    yield 0.7;
                } else {
                    yield 0.3;
                }
            }
            case MONITOR -> {
                if (agentName.contains("monitor") || agentName.contains("observe") || agentName.contains("ops")) {
                    yield 1.0;
                } else if (agentName.contains("devops") || agentName.contains("engineer")) {
                    yield 0.7;
                } else {
                    yield 0.4;
                }
            }
            case CUSTOM -> 0.5; // Neutral score for custom tasks
        };
    }
    
    private double getPolicyCompatibility(Agent agent, Task task) {
        // Simple policy compatibility check
        // In a real implementation, this would check agent policies against task requirements
        String policy = (String) agent.getMemory().get("policy");
        
        if (policy == null || policy.trim().isEmpty()) {
            return 0.5; // Neutral score for agents without specific policies
        }
        
        // Basic policy scoring based on task priority
        if (policy.toLowerCase().contains("high-priority") && task.getPriority().name().equals("HIGH")) {
            return 0.9;
        } else if (policy.toLowerCase().contains("batch") && task.getPriority().name().equals("LOW")) {
            return 0.8;
        }
        
        return 0.6; // Default policy compatibility
    }
    
    private int calculateExecutionTime(Task task) {
        // Simulate execution time based on task type and complexity
        int baseTime = switch (task.getType()) {
            case RESEARCH -> 2000; // 2 seconds
            case WRITE -> 1500;    // 1.5 seconds
            case CODE -> 3000;     // 3 seconds
            case ANALYZE -> 2500;  // 2.5 seconds
            case REVIEW -> 1000;   // 1 second
            case TRANSLATE -> 1800; // 1.8 seconds
            case TEST -> 2200;     // 2.2 seconds
            case DEPLOY -> 4000;   // 4 seconds
            case MONITOR -> 1200;  // 1.2 seconds
            case CUSTOM -> 2000;   // 2 seconds default
        };
        
        // Add some randomness (±50%)
        double multiplier = 0.5 + ThreadLocalRandom.current().nextDouble();
        return (int) (baseTime * multiplier);
    }
    
    private String generateTaskResult(Task task, Agent agent) {
        // Generate a realistic result based on task type
        return switch (task.getType()) {
            case RESEARCH -> String.format(
                "Research completed by %s. Found %d relevant sources and %d key insights related to: %s", 
                agent.getName(), 
                ThreadLocalRandom.current().nextInt(5, 15),
                ThreadLocalRandom.current().nextInt(3, 8),
                task.getGoal()
            );
            case WRITE -> String.format(
                "Content written by %s. Generated %d words covering the topic: %s", 
                agent.getName(),
                ThreadLocalRandom.current().nextInt(500, 2000),
                task.getGoal()
            );
            case CODE -> String.format(
                "Code implemented by %s. Created %d functions and %d test cases for: %s",
                agent.getName(),
                ThreadLocalRandom.current().nextInt(2, 8),
                ThreadLocalRandom.current().nextInt(5, 15),
                task.getGoal()
            );
            case ANALYZE -> String.format(
                "Analysis completed by %s. Processed data and identified %d patterns related to: %s",
                agent.getName(),
                ThreadLocalRandom.current().nextInt(3, 10),
                task.getGoal()
            );
            case REVIEW -> String.format(
                "Review completed by %s. Found %d issues and %d improvement suggestions for: %s",
                agent.getName(),
                ThreadLocalRandom.current().nextInt(0, 5),
                ThreadLocalRandom.current().nextInt(2, 8),
                task.getGoal()
            );
            case TRANSLATE -> String.format(
                "Translation completed by %s. Translated %d sentences for: %s",
                agent.getName(),
                ThreadLocalRandom.current().nextInt(10, 50),
                task.getGoal()
            );
            case TEST -> String.format(
                "Testing completed by %s. Executed %d test cases with %d passed for: %s",
                agent.getName(),
                ThreadLocalRandom.current().nextInt(20, 100),
                ThreadLocalRandom.current().nextInt(18, 98),
                task.getGoal()
            );
            case DEPLOY -> String.format(
                "Deployment completed by %s. Deployed to %d environments for: %s",
                agent.getName(),
                ThreadLocalRandom.current().nextInt(1, 4),
                task.getGoal()
            );
            case MONITOR -> String.format(
                "Monitoring setup by %s. Configured %d metrics and %d alerts for: %s",
                agent.getName(),
                ThreadLocalRandom.current().nextInt(5, 20),
                ThreadLocalRandom.current().nextInt(3, 10),
                task.getGoal()
            );
            case CUSTOM -> String.format(
                "Custom task completed by %s for: %s",
                agent.getName(),
                task.getGoal()
            );
        };
    }
}