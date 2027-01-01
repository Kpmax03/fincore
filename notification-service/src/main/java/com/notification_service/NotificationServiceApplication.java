
package com.notification_service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.notification_service.controller.NotificationController;
import com.notification_service.service.NotificationService;

import spark.Spark;

public class NotificationServiceApplication {

    public static void main(String[] args) {

        String serviceKey =
                System.getenv("NOTIFICATION_INTERNAL_SERVICE_KEY");

        if (serviceKey == null || serviceKey.isBlank()) {
            throw new IllegalStateException(
                    "NOTIFICATION_INTERNAL_SERVICE_KEY is not configured"
            );
        }

        Spark.port(8086);

        Spark.get("/health", (request, response) -> {
            response.type("application/json");

            return """
                    {
                        "status": "UP",
                        "service": "notification-service"
                    }
                    """;
        });

        NotificationService notificationService =
                new NotificationService();

        ObjectMapper objectMapper = new ObjectMapper();

        NotificationController notificationController =
                new NotificationController(
                        notificationService,
                        objectMapper,
                        serviceKey
                );

        notificationController.registerRoutes();

        System.out.println(
                "Notification Service running on port 8086"
        );
    }
}
