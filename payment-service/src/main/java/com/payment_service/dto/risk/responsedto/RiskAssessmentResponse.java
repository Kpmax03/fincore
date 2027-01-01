package com.payment_service.dto.risk.responsedto;


import java.util.List;
import java.util.UUID;

public record RiskAssessmentResponse(
        UUID paymentId,
        int riskScore,
        String decision,
        List<String> reasons
) {
}
