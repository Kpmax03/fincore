
package com.risk_engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.risk_engine.controller.RiskController;
import com.risk_engine.service.RiskEvaluationService;
import spark.Spark;

import java.util.Map;

public class RiskEngineApplication {

    public static void main(String[] args) {

        String serviceKey = System.getenv("RISK_INTERNAL_SERVICE_KEY");

        if (serviceKey == null || serviceKey.isBlank()) {
            throw new IllegalStateException(
                    "RISK_INTERNAL_SERVICE_KEY is not configured"
            );
        }

        Spark.port(8085);

        ObjectMapper objectMapper = new ObjectMapper();

        RiskEvaluationService riskEvaluationService =
                new RiskEvaluationService();

        RiskController riskController =
                new RiskController(
                        riskEvaluationService,
                        objectMapper,
                        serviceKey
                );

        Spark.get("/health", (request, response) -> {
            response.type("application/json");

            return objectMapper.writeValueAsString(
                    Map.of(
                            "service", "FinCore Risk Engine",
                            "status", "UP"
                    )
            );
        });

        riskController.registerRoutes();

        Spark.awaitInitialization();

        System.out.println(
                "FinCore Risk Engine started on port 8085"
        );
    }
}
