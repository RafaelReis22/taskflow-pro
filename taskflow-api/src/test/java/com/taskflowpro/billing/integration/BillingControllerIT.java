package com.taskflowpro.billing.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.infrastructure.persistence.EmailVerificationJpaRepository;
import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationJpaRepository;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationMemberJpaRepository;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import com.taskflowpro.user.infrastructure.persistence.UserJpaRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BillingController — Integração")
class BillingControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired EmailVerificationJpaRepository emailVerificationRepository;
    @Autowired OrganizationMemberJpaRepository orgMemberRepository;
    @Autowired OrganizationJpaRepository organizationRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Nested
    @DisplayName("GET /api/v1/billing/subscription/{organizationId}")
    class BuscarAssinatura {

        @Test
        @DisplayName("deve retornar assinatura FREE ao consultar org sem assinatura")
        void deveRetornarAssinaturaFree() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("billing-user@test.com"));
            UUID orgId = criarOrganizacao("billing-org", cookies);

            mockMvc.perform(get("/api/v1/billing/subscription/{orgId}", orgId)
                    .cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.plan").value("FREE"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
        }

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAuth() throws Exception {
            mockMvc.perform(get("/api/v1/billing/subscription/{orgId}", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("deve retornar assinatura já existente sem criar duplicata")
        void deveRetornarAssinaturaExistente() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("billing-exist@test.com"));
            UUID orgId = criarOrganizacao("billing-exist-org", cookies);

            mockMvc.perform(get("/api/v1/billing/subscription/{orgId}", orgId)
                    .cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.plan").value("FREE"));

            mockMvc.perform(get("/api/v1/billing/subscription/{orgId}", orgId)
                    .cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.plan").value("FREE"));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/billing/checkout/{organizationId}")
    class CriarCheckout {

        @Test
        @DisplayName("deve retornar 503 quando Stripe não configurado")
        void deveRetornarErroSemStripe() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("billing-checkout@test.com"));
            UUID orgId = criarOrganizacao("billing-checkout-org", cookies);

            mockMvc.perform(post("/api/v1/billing/checkout/{orgId}", orgId)
                    .param("plano", "PRO")
                    .cookie(cookies))
                .andExpect(status().isServiceUnavailable());
        }

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAuth() throws Exception {
            mockMvc.perform(post("/api/v1/billing/checkout/{orgId}", UUID.randomUUID())
                    .param("plano", "PRO"))
                .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/billing/portal/{organizationId}")
    class AbrirPortal {

        @Test
        @DisplayName("deve retornar 400 quando org não tem método de pagamento")
        void deveRetornarErroSemMetodoPagamento() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("billing-portal@test.com"));
            UUID orgId = criarOrganizacao("billing-portal-org", cookies);

            // Inicializa a assinatura FREE (sem stripeCustomerId)
            mockMvc.perform(get("/api/v1/billing/subscription/{orgId}", orgId)
                    .cookie(cookies))
                .andExpect(status().isOk());

            mockMvc.perform(post("/api/v1/billing/portal/{orgId}", orgId)
                    .cookie(cookies))
                .andExpect(status().isBadRequest());
        }
    }

    private User criarUsuarioAtivo(String email) {
        return userRepository.save(User.builder()
                .email(email)
                .emailNormalized(email.toLowerCase())
                .firstName("Billing")
                .lastName("User")
                .passwordHash(passwordEncoder.encode("Senha@123"))
                .status(UserStatus.ACTIVE)
                .emailVerifiedAt(Instant.now().minus(1, ChronoUnit.DAYS))
                .build());
    }

    private Cookie[] fazerLogin(User user) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new LoginRequest(user.getEmail(), "Senha@123"))))
            .andExpect(status().isOk())
            .andReturn();
        return result.getResponse().getCookies();
    }

    private UUID criarOrganizacao(String slug, Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/organizations")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new CreateOrganizationRequest("Empresa " + slug, slug, null, null)))
                .cookie(cookies))
            .andExpect(status().isCreated())
            .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(json.at("/data/id").asText());
    }
}
