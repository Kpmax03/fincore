package com.wallet_service.dto.responsedto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WalletFundingResponse(
        UUID walletId,
        BigDecimal amount,
        String currency,
        String reference,
        UUID ledgerTransactionId,
        String status,
        Instant createdAt
) {
}
