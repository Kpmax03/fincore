
package com.notification_service;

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
            return "{\"status\":\"UP\",\"service\":\"notification-service\"}";
        });

        System.out.println("Notification Service running on port 8086");
    }
}
