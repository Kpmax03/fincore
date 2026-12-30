package com.ledger_service.dto.responsedto;

import java.time.Instant;
import java.util.UUID;
import com.ledger_service.enums.LedgerAccountStatus;
import com.ledger_service.enums.LedgerAccountType;

public record LedgerAccountResponse(
        UUID id,
        UUID walletId,
        UUID userId,
        String currency,
        Instant createdAt,
        LedgerAccountStatus status,
        LedgerAccountType accountType
) {
}
