package com.payment_service.dto.ledger.responsedto;

import java.time.Instant;
import java.util.UUID;

public record LedgerTransactionStatusResponse(
        UUID id,
        String reference,
        String status,
        Instant createdAt
) {
}
