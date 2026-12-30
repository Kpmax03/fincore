package com.wallet_service.dto.responsedto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
        UUID id,
        UUID accountId,
        String entryType,
        BigDecimal amount,
        String currency,
        Instant createdAt
) {
}
