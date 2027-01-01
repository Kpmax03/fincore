package com.payment_service.dto.notification.requestdto;

import java.math.BigDecimal;
import java.util.UUID;

public record NotificationRequest(
        UUID paymentId,
        UUID userId,
        String recipient,
        BigDecimal amount,
        String currency,
        String paymentStatus,
        String message
) {}
