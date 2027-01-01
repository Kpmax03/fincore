
package com.notification_service.service;

import com.notification_service.dto.requestdto.NotificationRequest;
import com.notification_service.dto.responsedto.NotificationResponse;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public class NotificationService {

    private static final Set<String> SUPPORTED_STATUSES =
            Set.of("COMPLETED", "FAILED", "UNDER_REVIEW");

    public NotificationResponse sendNotification(
            NotificationRequest request
    ) {

        validateRequest(request);

        String notificationMessage =
                request.message() == null || request.message().isBlank()
                        ? buildMessage(request)
                        : request.message();

        System.out.println("========== FINCORE NOTIFICATION ==========");
        System.out.println("Payment ID : " + request.paymentId());
        System.out.println("Recipient  : " + request.recipient());
        System.out.println("Amount     : " + request.amount()
                + " " + request.currency());
        System.out.println("Status     : " + request.paymentStatus());
        System.out.println("Message    : " + notificationMessage);
        System.out.println("==========================================");

        return new NotificationResponse(
                UUID.randomUUID(),
                request.paymentId(),
                "LOGGED",
                notificationMessage,
                LocalDateTime.now()
        );
    }

    private void validateRequest(NotificationRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Notification request cannot be null"
            );
        }

        if (request.paymentId() == null || request.userId() == null) {
            throw new IllegalArgumentException(
                    "Payment ID and user ID are required"
            );
        }

        if (request.recipient() == null
                || request.recipient().isBlank()) {
            throw new IllegalArgumentException(
                    "Recipient is required"
            );
        }

        if (request.amount() == null
                || request.amount().signum() <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be positive"
            );
        }

        if (request.currency() == null
                || !request.currency().matches("[A-Za-z]{3}")) {
            throw new IllegalArgumentException(
                    "Currency must be a valid 3-letter code"
            );
        }

        if (request.paymentStatus() == null
                || !SUPPORTED_STATUSES.contains(
                request.paymentStatus().toUpperCase()
        )) {
            throw new IllegalArgumentException(
                    "Unsupported payment status"
            );
        }
    }

    private String buildMessage(NotificationRequest request) {

        return switch (request.paymentStatus().toUpperCase()) {
            case "COMPLETED" ->
                    "Your payment was completed successfully.";

            case "FAILED" ->
                    "Your payment could not be completed.";

            case "UNDER_REVIEW" ->
                    "Your payment is currently under review.";

            default -> throw new IllegalArgumentException(
                    "Unsupported payment status"
            );
        };
    }
}
