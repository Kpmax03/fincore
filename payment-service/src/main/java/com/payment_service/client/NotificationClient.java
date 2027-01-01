package com.payment_service.client;

import com.payment_service.dto.notification.requestdto.NotificationRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotificationClient {

    private final RestClient restClient;
    private final String serviceKey;

    public NotificationClient(
            RestClient.Builder builder,
            @Value("${notification.base-url}") String baseUrl,
            @Value("${notification.internal-service-key}") String serviceKey
    ) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.serviceKey = serviceKey;
    }

    public void sendNotification(NotificationRequest request) {

        restClient.post()
                .uri("/api/v1/notifications")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Internal-Service-Key", serviceKey)
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }
}

