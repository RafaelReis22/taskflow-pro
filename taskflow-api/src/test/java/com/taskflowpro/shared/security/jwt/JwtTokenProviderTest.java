package com.taskflowpro.shared.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JwtTokenProvider")
class JwtTokenProviderTest {

    private static final String PRIVATE_KEY_PATH = "classpath:keys/private.pem";
    private static final String PUBLIC_KEY_PATH = "classpath:keys/public.pem";

    private JwtProperties properties;
    private JwtTokenProvider provider;

    @BeforeEach
    void setUp() {
        properties = new JwtProperties();
        properties.setPrivateKeyPath(PRIVATE_KEY_PATH);
        properties.setPublicKeyPath(PUBLIC_KEY_PATH);
        properties.setIssuer("taskflow-pro");
        properties.setAudience("taskflow-pro-api");
        properties.setAccessTokenExpiryMinutes(15);
        properties.setRefreshTokenExpiryDays(7);

        provider = new JwtTokenProvider(properties, new DefaultResourceLoader());
        provider.init();
    }

    @Nested
    @DisplayName("generateAccessToken")
    class GenerateAccessToken {

        @Test
        @DisplayName("gera um JWT compacto com três partes separadas por ponto")
        void geraJwtComTresPartes() {
            String token = provider.generateAccessToken(
                UUID.randomUUID().toString(), "user@test.com", UUID.randomUUID().toString(), "MEMBER");

            assertThat(token).isNotBlank();
            assertThat(token.split("\\.")).hasSize(3);
        }

        @Test
        @DisplayName("inclui claims de email, orgId, role e type=access")
        void incluiClaimsEsperadas() {
            String userId = UUID.randomUUID().toString();
            String orgId = UUID.randomUUID().toString();

            String token = provider.generateAccessToken(userId, "user@test.com", orgId, "ADMIN");
            Claims claims = provider.validateToken(token);

            assertThat(claims.getSubject()).isEqualTo(userId);
            assertThat(claims.get("email", String.class)).isEqualTo("user@test.com");
            assertThat(claims.get("orgId", String.class)).isEqualTo(orgId);
            assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
            assertThat(claims.get("type", String.class)).isEqualTo("access");
            assertThat(claims.getIssuer()).isEqualTo("taskflow-pro");
        }

        @Test
        @DisplayName("usa string vazia como orgId quando organização é nula")
        void usaStringVaziaQuandoOrgIdNulo() {
            String token = provider.generateAccessToken(
                UUID.randomUUID().toString(), "user@test.com", null, "MEMBER");

            Claims claims = provider.validateToken(token);

            assertThat(claims.get("orgId", String.class)).isEmpty();
        }
    }

    @Nested
    @DisplayName("validateToken")
    class ValidateToken {

        @Test
        @DisplayName("lança JwtException quando o token expirou")
        void lancaExcecaoQuandoExpirado() {
            properties.setAccessTokenExpiryMinutes(-1);
            String tokenExpirado = provider.generateAccessToken(
                UUID.randomUUID().toString(), "user@test.com", null, "MEMBER");

            assertThatThrownBy(() -> provider.validateToken(tokenExpirado))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("expired");

        }

        @Test
        @DisplayName("lança JwtException quando o token está malformado")
        void lancaExcecaoQuandoMalformado() {
            assertThatThrownBy(() -> provider.validateToken("isso-nao-e-um-jwt"))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("malformed");
        }

        @Test
        @DisplayName("lança JwtException quando a assinatura é inválida")
        void lancaExcecaoQuandoAssinaturaInvalida() throws Exception {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair outroPar = generator.generateKeyPair();

            Instant now = Instant.now();
            String tokenComOutraChave = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .issuer("taskflow-pro")
                .audience().add("taskflow-pro-api").and()
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(900)))
                .signWith(outroPar.getPrivate(), Jwts.SIG.RS256)
                .compact();

            assertThatThrownBy(() -> provider.validateToken(tokenComOutraChave))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("signature");
        }

        @Test
        @DisplayName("lança JwtException quando o issuer não confere")
        void lancaExcecaoQuandoIssuerDiferente() {
            JwtProperties outrasPropriedades = new JwtProperties();
            outrasPropriedades.setPrivateKeyPath(PRIVATE_KEY_PATH);
            outrasPropriedades.setPublicKeyPath(PUBLIC_KEY_PATH);
            outrasPropriedades.setIssuer("outro-issuer");
            outrasPropriedades.setAudience("taskflow-pro-api");
            outrasPropriedades.setAccessTokenExpiryMinutes(15);
            JwtTokenProvider providerComOutroIssuer =
                new JwtTokenProvider(outrasPropriedades, new DefaultResourceLoader());
            providerComOutroIssuer.init();

            String tokenComOutroIssuer = providerComOutroIssuer.generateAccessToken(
                UUID.randomUUID().toString(), "user@test.com", null, "MEMBER");

            assertThatThrownBy(() -> provider.validateToken(tokenComOutroIssuer))
                .isInstanceOf(JwtException.class);
        }

        @Test
        @DisplayName("retorna claims válidas para um token recém-gerado")
        void retornaClaimsParaTokenValido() {
            String token = provider.generateAccessToken(
                UUID.randomUUID().toString(), "user@test.com", null, "MEMBER");

            Claims claims = provider.validateToken(token);

            assertThat(claims).isNotNull();
            assertThat(claims.getId()).isNotBlank();
        }
    }

    @Nested
    @DisplayName("isTokenValid")
    class IsTokenValid {

        @Test
        @DisplayName("retorna true para um token válido")
        void retornaTrueParaTokenValido() {
            String token = provider.generateAccessToken(
                UUID.randomUUID().toString(), "user@test.com", null, "MEMBER");

            assertThat(provider.isTokenValid(token)).isTrue();
        }

        @Test
        @DisplayName("retorna false para um token malformado")
        void retornaFalseParaTokenMalformado() {
            assertThat(provider.isTokenValid("token-invalido")).isFalse();
        }

        @Test
        @DisplayName("retorna false para um token expirado")
        void retornaFalseParaTokenExpirado() {
            properties.setAccessTokenExpiryMinutes(-5);
            String tokenExpirado = provider.generateAccessToken(
                UUID.randomUUID().toString(), "user@test.com", null, "MEMBER");

            assertThat(provider.isTokenValid(tokenExpirado)).isFalse();
        }
    }
}
