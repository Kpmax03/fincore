
package com.payment_service.client;

import com.payment_service.dto.risk.requestdto.RiskAssessmentRequest;
import com.payment_service.dto.risk.responsedto.RiskAssessmentResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RiskEngineClient {

    private final RestClient restClient;
    private final String serviceKey;

    public RiskEngineClient(
            RestClient.Builder builder,
            @Value("${risk-engine.base-url}") String baseUrl,
            @Value("${risk-engine.internal-service-key}") String serviceKey
    ) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .build();

        this.serviceKey = serviceKey;
    }

    public RiskAssessmentResponse assessRisk(
            RiskAssessmentRequest request
    ) {
        return restClient.post()
                .uri("/api/v1/risk/assess")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Internal-Service-Key", serviceKey)
                .body(request)
                .retrieve()
                .body(RiskAssessmentResponse.class);
    }
}
