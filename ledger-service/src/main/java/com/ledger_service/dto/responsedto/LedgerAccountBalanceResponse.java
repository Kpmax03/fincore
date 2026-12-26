package com.ledger_service.dto.responsedto;

import java.math.BigDecimal;
import java.util.UUID;

public record LedgerAccountBalanceResponse(
        UUID accountId,
        UUID walletId,
        String currency,
        BigDecimal balance
) {
}