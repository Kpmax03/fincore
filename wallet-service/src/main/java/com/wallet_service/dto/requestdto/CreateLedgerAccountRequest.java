package com.wallet_service.dto.requestdto;

import java.util.UUID;

public record CreateLedgerAccountRequest(
        UUID walletId,
        String currency
) {
}