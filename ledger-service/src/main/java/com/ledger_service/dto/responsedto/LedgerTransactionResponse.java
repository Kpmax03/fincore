package com.ledger_service.dto.responsedto;

import com.ledger_service.enums.LedgerTransactionStatus;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record LedgerTransactionResponse(
        UUID id,
        String reference,
        String description,
        LedgerTransactionStatus status,
        Instant createdAt,
        UUID reversalOfTransactionId,
        List<LedgerEntryResponse> entries
) {
}
