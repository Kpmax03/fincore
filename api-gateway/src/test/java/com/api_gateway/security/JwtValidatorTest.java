
package com.api_gateway.security;

import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtValidatorTest {

    @TempDir
    Path tempDir;

    private KeyPair keyPair;
    private JwtValidator validator;

    private static final String ISSUER = "fincore-user-service";

    @BeforeEach
    void setUp() throws Exception {

        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);
        keyPair = generator.generateKeyPair();

        String publicKeyPem =
                "-----BEGIN PUBLIC KEY-----\n"
                        + Base64.getMimeEncoder(64, new byte[]{'\n'})
                        .encodeToString(keyPair.getPublic().getEncoded())
                        + "\n-----END PUBLIC KEY-----";

        Path publicKeyFile = tempDir.resolve("public_key.pem");

        Files.writeString(publicKeyFile, publicKeyPem);

        validator = new JwtValidator(
                publicKeyFile.toString(),
                ISSUER
        );
    }

    private String generateToken(
            String issuer,
            Date expiration
    ) {
        return Jwts.builder()
                .subject("user@example.com")
                .issuer(issuer)
                .issuedAt(new Date(System.currentTimeMillis() - 1000))
                .expiration(expiration)
                .signWith(keyPair.getPrivate(), Jwts.SIG.RS256)
                .compact();
    }

    @Test
    void shouldAcceptValidToken() {

        String token = generateToken(
                ISSUER,
                new Date(System.currentTimeMillis() + 60_000)
        );

        assertTrue(validator.isTokenValid(token));
    }

    @Test
    void shouldRejectExpiredToken() {

        String token = generateToken(
                ISSUER,
                new Date(System.currentTimeMillis() - 60_000)
        );

        assertFalse(validator.isTokenValid(token));
    }

    @Test
    void shouldRejectTokenWithWrongIssuer() {

        String token = generateToken(
                "another-service",
                new Date(System.currentTimeMillis() + 60_000)
        );

        assertFalse(validator.isTokenValid(token));
    }

    @Test
    void shouldRejectTamperedToken() {

        String token = generateToken(
                ISSUER,
                new Date(System.currentTimeMillis() + 60_000)
        );

        String tamperedToken = token.substring(0, token.length() - 2) + "xx";

        assertFalse(validator.isTokenValid(tamperedToken));
    }

    @Test
    void shouldRejectMalformedToken() {

        assertFalse(validator.isTokenValid("this-is-not-a-jwt"));
    }
}
