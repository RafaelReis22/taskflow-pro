package com.taskflowpro.auth.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.application.service.MfaTotpService;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import com.taskflowpro.user.infrastructure.persistence.UserJpaRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Antes desse teste (e do endpoint que ele cobre) existir, MFA podia ser
// ativado via /setup + /enable mas nunca era de fato exigido no login —
// POST /auth/mfa/verify simplesmente não existia (404), então a conta
// continuava logando só com senha mesmo com MFA "ativado".
@DisplayName("MfaController — Integração")
class MfaControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired MfaTotpService totpService;

    @Nested
    @DisplayName("Login com MFA ativado")
    class LoginComMfa {

        @Test
        @DisplayName("deve retornar mfaRequired sem emitir cookies de sessão")
        void devePararNoMfaSemEmitirSessao() throws Exception {
            String secret = totpService.generateSecret();
            User user = criarUsuarioComMfa("mfa-login@test.com", secret);

            MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                        new LoginRequest(user.getEmail(), "Senha@123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mfaRequired").value(true))
                .andExpect(jsonPath("$.data.userId").value(user.getId().toString()))
                .andReturn();

            assertThat(result.getResponse().getCookies()).isEmpty();
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/mfa/verify")
    class Verify {

        @Test
        @DisplayName("deve emitir sessão com código TOTP válido")
        void deveEmitirSessaoComCodigoValido() throws Exception {
            String secret = totpService.generateSecret();
            User user = criarUsuarioComMfa("mfa-verify-ok@test.com", secret);
            int code = codigoValidoAgora(secret);

            mockMvc.perform(post("/api/v1/auth/mfa/verify")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"userId\":\"" + user.getId() + "\",\"code\":" + code + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.email").value(user.getEmail()))
                .andExpect(cookie().exists("access_token"));
        }

        @Test
        @DisplayName("deve rejeitar código inválido")
        void deveRejeitarCodigoInvalido() throws Exception {
            String secret = totpService.generateSecret();
            User user = criarUsuarioComMfa("mfa-verify-bad@test.com", secret);

            mockMvc.perform(post("/api/v1/auth/mfa/verify")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"userId\":\"" + user.getId() + "\",\"code\":1}"))
                .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("deve rejeitar quando usuário não tem MFA ativado")
        void deveRejeitarSemMfaAtivado() throws Exception {
            User user = userRepository.save(User.builder()
                .email("sem-mfa@test.com")
                .emailNormalized("sem-mfa@test.com")
                .passwordHash(passwordEncoder.encode("Senha@123"))
                .firstName("Sem")
                .lastName("Mfa")
                .status(UserStatus.ACTIVE)
                .emailVerifiedAt(Instant.now().minus(1, ChronoUnit.DAYS))
                .build());

            mockMvc.perform(post("/api/v1/auth/mfa/verify")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"userId\":\"" + user.getId() + "\",\"code\":123456}"))
                .andExpect(status().isUnprocessableEntity());
        }
    }

    private User criarUsuarioComMfa(String email, String secret) {
        return userRepository.save(User.builder()
            .email(email)
            .emailNormalized(email.toLowerCase())
            .passwordHash(passwordEncoder.encode("Senha@123"))
            .firstName("Test")
            .lastName("Mfa")
            .status(UserStatus.ACTIVE)
            .mfaEnabled(true)
            .mfaSecret(secret)
            .emailVerifiedAt(Instant.now().minus(1, ChronoUnit.DAYS))
            .build());
    }

    private int codigoValidoAgora(String secret) {
        long currentStep = Instant.now().getEpochSecond() / 30;
        return (int) ReflectionTestUtils.invokeMethod(totpService, "generateTotp", secret, currentStep);
    }
}
