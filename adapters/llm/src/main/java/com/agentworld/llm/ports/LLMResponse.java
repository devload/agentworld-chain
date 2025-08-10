package com.agentworld.llm.ports;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * LLM 응답 데이터
 */
public record LLMResponse(
    String content,
    String model,
    int promptTokens,
    int completionTokens,
    int totalTokens,
    double costUsd,
    long latencyMs,
    LocalDateTime timestamp,
    Map<String, Object> metadata
) {
    
    public static LLMResponse of(String content, String model, int promptTokens, int completionTokens, long latencyMs) {
        int totalTokens = promptTokens + completionTokens;
        double costUsd = calculateCost(model, promptTokens, completionTokens);
        
        return new LLMResponse(
            content,
            model,
            promptTokens,
            completionTokens,
            totalTokens,
            costUsd,
            latencyMs,
            LocalDateTime.now(),
            Map.of()
        );
    }
    
    private static double calculateCost(String model, int promptTokens, int completionTokens) {
        // Claude 3 pricing (per 1M tokens)
        return switch (model.toLowerCase()) {
            case "claude-3-opus" -> (promptTokens * 15.0 + completionTokens * 75.0) / 1_000_000;
            case "claude-3-sonnet", "claude-3.5-sonnet" -> (promptTokens * 3.0 + completionTokens * 15.0) / 1_000_000;
            case "claude-3-haiku" -> (promptTokens * 0.25 + completionTokens * 1.25) / 1_000_000;
            default -> 0.0;
        };
    }
}