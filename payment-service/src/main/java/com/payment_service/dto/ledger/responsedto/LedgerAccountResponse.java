package com.payment_service.dto.ledger.responsedto;

import java.time.Instant;
import java.util.UUID;

public record LedgerAccountResponse(
        UUID id,
        UUID walletId,
        UUID userId,
        String currency,
        Instant createdAt,
        String status
) {
}