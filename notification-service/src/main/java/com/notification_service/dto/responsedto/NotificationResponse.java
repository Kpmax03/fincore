package com.notification_service.dto.responsedto;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificationResponse(
        UUID notificationId,
        UUID paymentId,
        String status,
        String message,
        LocalDateTime createdAt
) {}
