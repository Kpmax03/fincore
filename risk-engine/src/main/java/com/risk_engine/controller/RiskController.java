
package com.risk_engine.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.risk_engine.dto.requestdto.RiskAssessmentRequest;
import com.risk_engine.dto.responsedto.RiskAssessmentResponse;
import com.risk_engine.service.RiskEvaluationService;
import spark.Spark;

import java.util.Map;

public class RiskController {

    private final RiskEvaluationService riskEvaluationService;
    private final ObjectMapper objectMapper;
    private final String internalServiceKey;

    public RiskController(
            RiskEvaluationService riskEvaluationService,
            ObjectMapper objectMapper,
            String internalServiceKey
    ) {
        this.riskEvaluationService = riskEvaluationService;
        this.objectMapper = objectMapper;
        this.internalServiceKey = internalServiceKey;
    }

    public void registerRoutes() {

        Spark.post("/api/v1/risk/assess", (request, response) -> {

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
                RiskAssessmentRequest riskRequest =
                        objectMapper.readValue(
                                request.body(),
                                RiskAssessmentRequest.class
                        );

                RiskAssessmentResponse result =
                        riskEvaluationService.assessRisk(riskRequest);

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
