package com.agentworld.domain;

import java.math.BigDecimal;

public record AgentPolicy(
    String modelName,
    int maxConcurrency,
    BigDecimal budgetUsd,
    int maxTokensPerRequest,
    boolean enableCaching,
    int retryAttempts
) {
    public static AgentPolicy defaultPolicy() {
        return new AgentPolicy(
            "gpt-4o-mini",
            1,
            BigDecimal.valueOf(5.0),
            4000,
            true,
            3
        );
    }
    
    @Override
    public String toString() {
        return modelName + " (maxConcurrency:" + maxConcurrency + ")";
    }
}