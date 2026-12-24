
package com.wallet_service.dto.responsedto;

import com.wallet_service.enums.WalletStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WalletResponse(
        UUID id,
        UUID userId,
        String currency,
        BigDecimal balance,
        WalletStatus status,
        Instant createdAt
) {}
