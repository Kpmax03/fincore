package com.ledger_service.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalServiceKeyValidator {

    private final byte[] expectedKey;

    public InternalServiceKeyValidator(
            @Value("${ledger.internal-service-key}") String expectedKey
    ) {
        this.expectedKey = expectedKey.getBytes(StandardCharsets.UTF_8);
    }

    public boolean isValid(String providedKey) {
        if (providedKey == null || providedKey.isBlank()) {
            return false;
        }

        return MessageDigest.isEqual(
                expectedKey,
                providedKey.getBytes(StandardCharsets.UTF_8)
        );
    }
}
