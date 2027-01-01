package com.risk_engine.dto.responsedto;


import com.risk_engine.model.RiskDecision;

import java.util.List;
import java.util.UUID;

public record RiskAssessmentResponse(
        UUID paymentId,
        int riskScore,
        RiskDecision decision,
        List<String> reasons
) {
}
