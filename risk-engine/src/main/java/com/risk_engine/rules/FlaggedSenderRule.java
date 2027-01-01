package com.risk_engine.rules;

import com.risk_engine.dto.requestdto.RiskAssessmentRequest;
import com.risk_engine.model.RiskRuleResult;

public class FlaggedSenderRule implements RiskRule{

    @Override
    public RiskRuleResult evaluate(RiskAssessmentRequest request) {

        if (request.senderFlagged()) {
            return new RiskRuleResult(
                    30,
                    "Sender account is flagged"
            );
        }

        return new RiskRuleResult(0, null);
    }
}
