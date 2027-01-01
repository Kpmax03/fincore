package com.risk_engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import spark.Spark;

import java.util.Map;

public class RiskEngineApplication {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static void main(String[] args) {

        Spark.port(8085);

        Spark.get("/health", (request, response) -> {

            response.type("application/json");

            return objectMapper.writeValueAsString(
                    Map.of(
                            "service", "FinCore Risk Engine",
                            "status", "UP"
                    )
            );
        });

        System.out.println("Risk Engine started on port 8085");
    }
}
