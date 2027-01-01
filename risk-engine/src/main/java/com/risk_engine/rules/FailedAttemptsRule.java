package com.risk_engine.rules;

import com.risk_engine.dto.requestdto.RiskAssessmentRequest;
import com.risk_engine.model.RiskRuleResult;

public class FailedAttemptsRule {

    public RiskRuleResult evaluate(RiskAssessmentRequest request) {

        if (request.failedAttempts() >= 3) {
            return new RiskRuleResult(
                    20,
                    "Multiple recent failed attempts"
            );
        }

        return new RiskRuleResult(0, null);
    }
}