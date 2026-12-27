
package com.api_gateway.security;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtValidator jwtValidator;

    public JwtAuthenticationFilter(JwtValidator jwtValidator) {
        this.jwtValidator = jwtValidator;
    }

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain
    ) {

        String path = exchange.getRequest()
                .getURI()
                .getPath();

        // Public endpoints
        if (isPublicEndpoint(path)
                || "OPTIONS".equalsIgnoreCase(
                exchange.getRequest().getMethod().name())) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange.getResponse(), "Bearer token is required");
        }

        String token = authHeader.substring(7).trim();

        if (token.isEmpty() || !jwtValidator.isTokenValid(token)) {
            return unauthorized(exchange.getResponse(), "Bearer token is invalid or expired");
        }

        return chain.filter(exchange);
    }

    private boolean isPublicEndpoint(String path) {
        return path.equals("/api/v1/users/register")
                || path.equals("/api/v1/auth/login");
    }

    private Mono<Void> unauthorized(
            ServerHttpResponse response,
            String message
    ) {
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(
                org.springframework.http.MediaType.APPLICATION_JSON
        );

        byte[] body = (
                "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\""
                        + message
                        + "\"}"
        ).getBytes(java.nio.charset.StandardCharsets.UTF_8);

        return response.writeWith(
                Mono.just(response.bufferFactory().wrap(body))
        );
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
