package com.agentworld.llm.ports;

import java.time.LocalDateTime;

/**
 * LLM 사용량 정보
 */
public record LLMUsage(
    int totalRequests,
    int totalTokens,
    double totalCostUsd,
    int requestsPerMinute,
    int tokensPerMinute,
    LocalDateTime periodStart,
    LocalDateTime periodEnd
) {
    
    public static LLMUsage empty() {
        LocalDateTime now = LocalDateTime.now();
        return new LLMUsage(0, 0, 0.0, 0, 0, now, now);
    }
    
    public LLMUsage addRequest(int tokens, double cost) {
        return new LLMUsage(
            totalRequests + 1,
            totalTokens + tokens,
            totalCostUsd + cost,
            requestsPerMinute + 1,
            tokensPerMinute + tokens,
            periodStart,
            LocalDateTime.now()
        );
    }
}