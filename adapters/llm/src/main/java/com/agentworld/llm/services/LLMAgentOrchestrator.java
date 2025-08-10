package com.agentworld.llm.services;

import com.agentworld.application.AgentOrchestrator;
import com.agentworld.domain.Agent;
import com.agentworld.domain.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * LLM을 사용하는 AgentOrchestrator 구현
 * 실제 Claude를 통해 작업을 수행합니다.
 */
@Service
@Primary  // 이 구현을 기본으로 사용
public class LLMAgentOrchestrator implements AgentOrchestrator {
    
    private static final Logger logger = LoggerFactory.getLogger(LLMAgentOrchestrator.class);
    
    private final LLMService llmService;
    
    public LLMAgentOrchestrator(LLMService llmService) {
        this.llmService = llmService;
    }
    
    @Override
    public CompletableFuture<Agent> assignBestAgent(Task task, List<Agent> availableAgents) {
        return CompletableFuture.supplyAsync(() -> {
            logger.info("Assigning best agent for task {} from {} available agents", 
                       task.getId(), availableAgents.size());
            
            if (availableAgents.isEmpty()) {
                throw new IllegalArgumentException("No available agents");
            }
            
            // Find the agent with highest compatibility
            Agent bestAgent = availableAgents.stream()
                .max((a1, a2) -> Double.compare(
                    calculateAgentTaskCompatibility(a1, task),
                    calculateAgentTaskCompatibility(a2, task)
                ))
                .orElse(availableAgents.get(0));
            
            logger.info("Selected agent {} for task {}", bestAgent.getName(), task.getId());
            return bestAgent;
        });
    }
    
    @Override
    public CompletableFuture<String> executeTask(Task task, Agent agent) {
        logger.info("Executing task {} with agent {} using LLM", task.getId(), agent.getName());
        
        // Use LLM service to actually execute the task
        return llmService.executeTask(agent, task)
            .thenApply(result -> {
                logger.info("Task {} completed by agent {} via LLM", task.getId(), agent.getName());
                return result;
            })
            .exceptionally(ex -> {
                logger.error("Failed to execute task {} with LLM", task.getId(), ex);
                // Fallback to simple response
                return String.format("Task %s processed by %s (LLM unavailable: %s)", 
                                   task.getId(), agent.getName(), ex.getMessage());
            });
    }
    
    @Override
    public boolean isAgentAvailable(Agent agent) {
        // Check if agent is idle and has reasonable memory usage
        return agent.isIdle() && agent.getMemoryUsage() < 0.8;
    }
    
    @Override
    public double calculateAgentTaskCompatibility(Agent agent, Task task) {
        double score = 0.5; // Base score
        
        // Factor 1: Agent availability (40% weight)
        if (isAgentAvailable(agent)) {
            score += 0.4;
        }
        
        // Factor 2: Skill match (30% weight)  
        String taskTypeLower = task.getType().name().toLowerCase();
        for (String skill : agent.getSkills()) {
            if (skill.toLowerCase().contains(taskTypeLower) || 
                taskTypeLower.contains(skill.toLowerCase())) {
                score += 0.3;
                break;
            }
        }
        
        // Factor 3: Role match (20% weight)
        String roleLower = agent.getRole().toLowerCase();
        if (roleLower.contains(taskTypeLower) || matchesTaskType(roleLower, task)) {
            score += 0.2;
        }
        
        // Factor 4: Memory usage (10% weight) - lower is better
        score += (1.0 - agent.getMemoryUsage()) * 0.1;
        
        return Math.min(1.0, score); // Cap at 1.0
    }
    
    private boolean matchesTaskType(String role, Task task) {
        return switch (task.getType()) {
            case RESEARCH -> role.contains("research") || role.contains("analyst");
            case WRITE -> role.contains("writer") || role.contains("content");
            case CODE -> role.contains("developer") || role.contains("engineer") || role.contains("programmer");
            case ANALYZE -> role.contains("analyst") || role.contains("data");
            case REVIEW -> role.contains("reviewer") || role.contains("qa");
            case TRANSLATE -> role.contains("translator") || role.contains("language");
            case TEST -> role.contains("tester") || role.contains("qa");
            case DEPLOY -> role.contains("devops") || role.contains("ops");
            case MONITOR -> role.contains("monitor") || role.contains("observer");
            case CUSTOM -> true; // Accept any agent for custom tasks
        };
    }
}