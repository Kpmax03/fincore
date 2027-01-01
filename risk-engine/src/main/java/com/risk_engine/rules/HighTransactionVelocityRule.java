package com.risk_engine.rules;

import com.risk_engine.dto.requestdto.RiskAssessmentRequest;
import com.risk_engine.model.RiskRuleResult;

public class HighTransactionVelocityRule implements RiskRule{

    @Override
    public RiskRuleResult evaluate(RiskAssessmentRequest request) {

        if (request.recentTransactionCount() > 10) {
            return new RiskRuleResult(
                    30,
                    "High transaction velocity"
            );
        }

        return new RiskRuleResult(0, null);
    }
}
