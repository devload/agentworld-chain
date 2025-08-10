package com.agentworld.domain;

import java.math.BigDecimal;

public record CostInfo(
    BigDecimal modelCost,
    BigDecimal toolCost,
    long processingTimeMs,
    int tokensUsed,
    String currency
) {
    public static CostInfo zero() {
        return new CostInfo(
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            0L,
            0,
            "USD"
        );
    }

    public BigDecimal getTotalCost() {
        return modelCost.add(toolCost);
    }
}