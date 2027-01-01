package com.risk_engine.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.risk_engine.dto.requestdto.RiskAssessmentRequest;
import com.risk_engine.dto.responsedto.RiskAssessmentResponse;
import com.risk_engine.service.RiskEvaluationService;
import spark.Spark;

import java.util.Map;

public class RiskController {

    private final RiskEvaluationService riskEvaluationService;
    private final ObjectMapper objectMapper;

    public RiskController(
            RiskEvaluationService riskEvaluationService,
            ObjectMapper objectMapper
    ) {
        this.riskEvaluationService = riskEvaluationService;
        this.objectMapper = objectMapper;
    }

    public void registerRoutes() {

        Spark.post("/api/v1/risk/assess", (request, response) -> {

            response.type("application/json");

            try {
                RiskAssessmentRequest riskRequest =
                        objectMapper.readValue(
                                request.body(),
                                RiskAssessmentRequest.class
                        );

                RiskAssessmentResponse result =
                        riskEvaluationService.evaluate(riskRequest);

                response.status(200);

                return objectMapper.writeValueAsString(result);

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
