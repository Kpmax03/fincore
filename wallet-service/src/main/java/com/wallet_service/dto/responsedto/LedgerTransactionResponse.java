package com.wallet_service.dto.responsedto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record LedgerTransactionResponse(
        UUID id,
        String reference,
        String description,
        String status,
        Instant createdAt,
        UUID reversalOfTransactionId,
        List<LedgerEntryResponse> entries
) {
}