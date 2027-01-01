package com.risk_engine.rules;

import com.risk_engine.dto.requestdto.RiskAssessmentRequest;
import com.risk_engine.model.RiskRuleResult;

public class NewRecipientRule implements RiskRule{

    @Override
    public RiskRuleResult evaluate(RiskAssessmentRequest request) {

        if (request.newRecipient()) {
            return new RiskRuleResult(
                    15,
                    "First payment to this recipient"
            );
        }

        return new RiskRuleResult(0, null);
    }
}
