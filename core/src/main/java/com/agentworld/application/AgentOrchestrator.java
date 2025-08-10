package com.agentworld.application;

import com.agentworld.domain.Agent;
import com.agentworld.domain.Task;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface AgentOrchestrator {
    
    /**
     * 작업에 최적의 에이전트를 할당합니다.
     */
    CompletableFuture<Agent> assignBestAgent(Task task, List<Agent> availableAgents);
    
    /**
     * 작업을 에이전트에게 전송하고 실행합니다.
     */
    CompletableFuture<String> executeTask(Task task, Agent agent);
    
    /**
     * 에이전트의 작업 부하를 확인합니다.
     */
    boolean isAgentAvailable(Agent agent);
    
    /**
     * 에이전트의 스킬셋이 작업에 적합한지 확인합니다.
     */
    double calculateAgentTaskCompatibility(Agent agent, Task task);
}