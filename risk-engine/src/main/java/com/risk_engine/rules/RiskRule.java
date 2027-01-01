package com.risk_engine.rules;

import com.risk_engine.dto.requestdto.RiskAssessmentRequest;
import com.risk_engine.model.RiskRuleResult;

public interface RiskRule {

    RiskRuleResult evaluate(RiskAssessmentRequest request);
}
