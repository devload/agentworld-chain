package com.agentworld.llm.services;

import com.agentworld.domain.Agent;
import com.agentworld.domain.Task;
import com.agentworld.llm.ports.LLMProvider;
import com.agentworld.llm.ports.LLMResponse;
import com.agentworld.llm.ports.LLMSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LLM 서비스 - 여러 Provider를 관리하고 작업을 분배합니다.
 */
@Service
public class LLMService {
    
    private static final Logger logger = LoggerFactory.getLogger(LLMService.class);
    
    private final Map<String, LLMProvider> providers;
    private final Map<String, LLMSession> activeSessions;
    private LLMProvider defaultProvider;
    
    public LLMService(List<LLMProvider> providerList) {
        this.providers = new ConcurrentHashMap<>();
        this.activeSessions = new ConcurrentHashMap<>();
        
        // Register all available providers
        for (LLMProvider provider : providerList) {
            registerProvider(provider);
        }
    }
    
    public void registerProvider(LLMProvider provider) {
        providers.put(provider.getName(), provider);
        if (defaultProvider == null && provider.isAvailable()) {
            defaultProvider = provider;
            logger.info("Set default LLM provider: {}", provider.getName());
        }
    }
    
    /**
     * Agent가 Task를 실행하도록 LLM에 요청합니다.
     */
    public CompletableFuture<String> executeTask(Agent agent, Task task) {
        LLMProvider provider = selectProvider(agent);
        
        // Build prompts based on agent and task
        String systemPrompt = buildSystemPrompt(agent);
        String userPrompt = buildUserPrompt(task);
        
        logger.info("Executing task {} with agent {} using {}", 
                   task.getId(), agent.getName(), provider.getName());
        
        return provider.execute(task, systemPrompt, userPrompt)
            .thenApply(response -> {
                logger.info("Task {} completed by {}, tokens: {}, cost: ${}", 
                           task.getId(), agent.getName(), 
                           response.totalTokens(), response.costUsd());
                return response.content();
            });
    }
    
    /**
     * Agent를 위한 대화형 세션을 시작합니다.
     */
    public CompletableFuture<LLMSession> startAgentSession(Agent agent) {
        LLMProvider provider = selectProvider(agent);
        String systemPrompt = buildSystemPrompt(agent);
        
        return provider.startSession(agent.getId(), systemPrompt)
            .thenApply(session -> {
                activeSessions.put(agent.getId(), session);
                logger.info("Started session for agent {}", agent.getName());
                return session;
            });
    }
    
    /**
     * Agent 세션에 메시지를 보냅니다.
     */
    public CompletableFuture<String> sendAgentMessage(Agent agent, String message) {
        LLMSession session = activeSessions.get(agent.getId());
        if (session == null) {
            // Start new session if not exists
            return startAgentSession(agent)
                .thenCompose(s -> {
                    LLMProvider provider = selectProvider(agent);
                    return provider.sendMessage(s, message);
                })
                .thenApply(LLMResponse::content);
        }
        
        LLMProvider provider = selectProvider(agent);
        return provider.sendMessage(session, message)
            .thenApply(LLMResponse::content);
    }
    
    /**
     * Agent 세션을 종료합니다.
     */
    public void endAgentSession(Agent agent) {
        LLMSession session = activeSessions.remove(agent.getId());
        if (session != null) {
            LLMProvider provider = selectProvider(agent);
            provider.endSession(session);
            logger.info("Ended session for agent {}", agent.getName());
        }
    }
    
    /**
     * 사용 가능한 Provider 목록을 반환합니다.
     */
    public List<String> getAvailableProviders() {
        return providers.values().stream()
            .filter(LLMProvider::isAvailable)
            .map(LLMProvider::getName)
            .toList();
    }
    
    /**
     * Agent에 적합한 Provider를 선택합니다.
     */
    private LLMProvider selectProvider(Agent agent) {
        // For now, use default provider
        // Future: Select based on agent policy or task requirements
        if (defaultProvider == null || !defaultProvider.isAvailable()) {
            defaultProvider = providers.values().stream()
                .filter(LLMProvider::isAvailable)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No available LLM provider"));
        }
        return defaultProvider;
    }
    
    /**
     * Agent를 위한 시스템 프롬프트를 생성합니다.
     */
    private String buildSystemPrompt(Agent agent) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are ").append(agent.getName());
        prompt.append(", a specialized AI agent with the role of ").append(agent.getRole()).append(".\n\n");
        
        if (!agent.getSkills().isEmpty()) {
            prompt.append("Your skills include: ")
                  .append(String.join(", ", agent.getSkills()))
                  .append(".\n");
        }
        
        if (!agent.getTools().isEmpty()) {
            prompt.append("You have access to the following tools: ")
                  .append(String.join(", ", agent.getTools()))
                  .append(".\n");
        }
        
        // Add policy if exists
        if (agent.getMemory().containsKey("policy")) {
            prompt.append("\nSpecial instructions: ")
                  .append(agent.getMemory().get("policy"))
                  .append("\n");
        }
        
        prompt.append("\nPlease complete the assigned task efficiently and accurately.");
        
        return prompt.toString();
    }
    
    /**
     * Task를 위한 사용자 프롬프트를 생성합니다.
     */
    private String buildUserPrompt(Task task) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Task Type: ").append(task.getType()).append("\n");
        prompt.append("Goal: ").append(task.getGoal()).append("\n");
        
        if (!task.getInput().isEmpty()) {
            prompt.append("Input: ").append(task.getInput()).append("\n");
        }
        
        if (!task.getConstraints().isEmpty()) {
            prompt.append("Constraints:\n");
            for (String constraint : task.getConstraints()) {
                prompt.append("- ").append(constraint).append("\n");
            }
        }
        
        prompt.append("\nPlease complete this task and provide a detailed response.");
        
        return prompt.toString();
    }
}