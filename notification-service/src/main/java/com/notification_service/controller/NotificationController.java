
package com.notification_service.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.notification_service.dto.requestdto.NotificationRequest;
import com.notification_service.dto.responsedto.NotificationResponse;
import com.notification_service.service.NotificationService;

import spark.Spark;

import java.util.Map;

public class NotificationController {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;
    private final String internalServiceKey;

    public NotificationController(
            NotificationService notificationService,
            ObjectMapper objectMapper,
            String internalServiceKey
    ) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
        this.internalServiceKey = internalServiceKey;
    }

    public void registerRoutes() {

        Spark.post("/api/v1/notifications", (request, response) -> {

            response.type("application/json");

            String providedKey =
                    request.headers("X-Internal-Service-Key");

            if (providedKey == null
                    || !providedKey.equals(internalServiceKey)) {

                response.status(403);

                return objectMapper.writeValueAsString(
                        Map.of("message", "Forbidden")
                );
            }

            try {
                NotificationRequest notificationRequest =
                        objectMapper.readValue(
                                request.body(),
                                NotificationRequest.class
                        );

                NotificationResponse result =
                        notificationService.sendNotification(
                                notificationRequest
                        );

                response.status(200);

                return objectMapper.writeValueAsString(result);

            } catch (JsonProcessingException exception) {

                response.status(400);

                return objectMapper.writeValueAsString(
                        Map.of(
                                "status", 400,
                                "message", "Invalid JSON request body"
                        )
                );

            } catch (IllegalArgumentException exception) {

                response.status(400);

                return objectMapper.writeValueAsString(
                        Map.of(
                                "status", 400,
                                "message", exception.getMessage()
                        )
                );
            }
        });
    }
}
