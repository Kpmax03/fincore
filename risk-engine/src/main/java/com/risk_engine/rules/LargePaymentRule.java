package com.risk_engine.rules;

import com.risk_engine.dto.requestdto.RiskAssessmentRequest;
import com.risk_engine.model.RiskRuleResult;

import java.math.BigDecimal;

public class LargePaymentRule implements RiskRule{

    private static final BigDecimal THRESHOLD =
            new BigDecimal("10000");

    @Override
    public RiskRuleResult evaluate(RiskAssessmentRequest request) {

        if (request.amount().compareTo(THRESHOLD) > 0) {
            return new RiskRuleResult(25, "Large payment amount");
        }

        return new RiskRuleResult(0, null);
    }
}
