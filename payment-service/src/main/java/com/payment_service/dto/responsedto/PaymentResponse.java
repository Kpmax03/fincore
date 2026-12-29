package com.payment_service.dto.responsedto;

import com.payment_service.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID senderWalletId,
        UUID receiverWalletId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        String reference,
        String failureReason,
        Instant createdAt,
        Instant updatedAt
) {}
