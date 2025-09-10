package com.taskflowpro.shared.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.util.io.pem.PemReader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class JwtTokenProvider {

    private final JwtProperties properties;
    private final ResourceLoader resourceLoader;

    private PrivateKey privateKey;
    private PublicKey publicKey;

    public JwtTokenProvider(JwtProperties properties, ResourceLoader resourceLoader) {
        this.properties = properties;
        this.resourceLoader = resourceLoader;
    }

    @PostConstruct
    public void init() {
        try {
            this.privateKey = loadPrivateKey(properties.getPrivateKeyPath());
            this.publicKey = loadPublicKey(properties.getPublicKeyPath());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load JWT RSA keys", e);
        }
    }

    public String generateAccessToken(String userId, String email, String orgId, String role) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(properties.getAccessTokenExpiryMinutes() * 60L);

        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(userId)
            .issuer(properties.getIssuer())
            .audience().add(properties.getAudience()).and()
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .claims(Map.of(
                "email", email,
                "orgId", orgId != null ? orgId : "",
                "role", role,
                "type", "access"
            ))
            .signWith(privateKey, Jwts.SIG.RS256)
            .compact();
    }

    public Claims validateToken(String token) {
        try {
            return Jwts.parser()
                .verifyWith(publicKey)
                .requireIssuer(properties.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        } catch (ExpiredJwtException e) {
            throw new JwtException("JWT token has expired");
        } catch (MalformedJwtException e) {
            throw new JwtException("JWT token is malformed");
        } catch (SignatureException e) {
            throw new JwtException("JWT signature is invalid");
        } catch (JwtException e) {
            throw new JwtException("JWT token is invalid: " + e.getMessage());
        }
    }

    public boolean isTokenValid(String token) {
        try {
            validateToken(token);
            return true;
        } catch (JwtException e) {
            return false;
        }
    }

    private PrivateKey loadPrivateKey(String path) throws Exception {
        Resource resource = resourceLoader.getResource(path);
        try (PemReader pemReader = new PemReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            byte[] content = pemReader.readPemObject().getContent();
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(content);
            return KeyFactory.getInstance("RSA").generatePrivate(spec);
        }
    }

    private PublicKey loadPublicKey(String path) throws Exception {
        Resource resource = resourceLoader.getResource(path);
        try (PemReader pemReader = new PemReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            byte[] content = pemReader.readPemObject().getContent();
            X509EncodedKeySpec spec = new X509EncodedKeySpec(content);
            return KeyFactory.getInstance("RSA").generatePublic(spec);
        }
    }
}
