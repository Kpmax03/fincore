package com.api_gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.UUID;

@Component
public class JwtValidator {

    private final PublicKey publicKey;
    private final String issuer;

    public JwtValidator(
            @Value("${jwt.public-key-path}") String publicKeyPath,
            @Value("${jwt.issuer}") String issuer
    ) throws IOException, GeneralSecurityException {

        this.publicKey = loadPublicKey(publicKeyPath);
        this.issuer = issuer;
    }

    private PublicKey loadPublicKey(String path)
            throws IOException, GeneralSecurityException {

        String key = Files.readString(Path.of(path))
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");

        byte[] decoded = Base64.getDecoder().decode(key);

        X509EncodedKeySpec keySpec =
                new X509EncodedKeySpec(decoded);

        return KeyFactory.getInstance("RSA")
                .generatePublic(keySpec);
    }

    public boolean isTokenValid(String token) {
        try {
            Claims claims = extractAllClaims(token);

            if (!issuer.equals(claims.getIssuer())) {
                return false;
            }

            String subject = claims.getSubject();

            if (subject == null || subject.isBlank()) {
                return false;
            }

            UUID.fromString(subject);

            return true;

        } catch (RuntimeException ex) {
            return false;
        }
    }
    private Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(publicKey)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
