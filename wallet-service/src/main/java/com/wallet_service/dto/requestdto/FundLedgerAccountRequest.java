package com.wallet_service.dto.requestdto;

import java.math.BigDecimal;
import java.util.UUID;

public record FundLedgerAccountRequest(
        UUID walletId,
        UUID userId,
        BigDecimal amount,
        String currency,
        String reference
) {
}