package com.risk_engine.model;

public record RiskRuleResult(
        int score,
        String reason
) {
}
