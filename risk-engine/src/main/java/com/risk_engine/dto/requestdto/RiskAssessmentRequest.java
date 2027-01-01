package com.risk_engine.dto.requestdto;

import java.math.BigDecimal;
import java.util.UUID;

public record RiskAssessmentRequest(
        UUID paymentId,
        UUID senderWalletId,
        UUID receiverWalletId,
        BigDecimal amount,
        String currency,
        int recentTransactionCount,
        boolean newRecipient,
        int failedAttempts,
        boolean senderFlagged
) {
}
