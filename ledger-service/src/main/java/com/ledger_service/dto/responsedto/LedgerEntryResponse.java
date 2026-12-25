package com.ledger_service.dto.responsedto;

import com.ledger_service.enums.EntryType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

public record LedgerEntryResponse(
        UUID id,
        UUID accountId,
        EntryType entryType,
        BigDecimal amount,
        String currency,
        Instant createdAt
) {
}