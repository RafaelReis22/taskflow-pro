package com.taskflowpro.webhook.integration;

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
import com.taskflowpro.webhook.application.dto.request.CreateWebhookRequest;
import com.taskflowpro.webhook.domain.enums.WebhookEventType;
import com.taskflowpro.webhook.infrastructure.persistence.WebhookDeliveryJpaRepository;
import com.taskflowpro.webhook.infrastructure.persistence.WebhookJpaRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("WebhookController — Integração")
class WebhookControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired EmailVerificationJpaRepository emailVerificationRepository;
    @Autowired OrganizationMemberJpaRepository orgMemberRepository;
    @Autowired OrganizationJpaRepository organizationRepository;
    @Autowired WebhookDeliveryJpaRepository webhookDeliveryRepository;
    @Autowired WebhookJpaRepository webhookRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void limparBanco() {
        webhookDeliveryRepository.deleteAll();
        webhookRepository.deleteAll();
        orgMemberRepository.deleteAll();
        organizationRepository.deleteAll();
        emailVerificationRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Nested
    @DisplayName("POST /api/v1/organizations/{orgId}/webhooks")
    class Criar {

        @Test
        @DisplayName("deve criar webhook com dados válidos")
        void deveCriarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("owner@test.com"));
            UUID orgId = criarOrganizacao("empresa-wh", cookies);

            CreateWebhookRequest req = new CreateWebhookRequest(
                "Webhook CI",
                "https://ci.example.com/hooks/taskflow",
                List.of(WebhookEventType.TASK_CREATED, WebhookEventType.TASK_UPDATED),
                null);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/webhooks", orgId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Webhook CI"))
                .andExpect(jsonPath("$.data.url").value("https://ci.example.com/hooks/taskflow"));

            assertThat(webhookRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("deve retornar 422 para URL inválida")
        void deveRetornar422UrlInvalida() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("owner@test.com"));
            UUID orgId = criarOrganizacao("empresa-wh-422", cookies);

            CreateWebhookRequest req = new CreateWebhookRequest(
                "Webhook Inválido",
                "nao-e-uma-url",
                List.of(WebhookEventType.TASK_CREATED),
                null);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/webhooks", orgId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isUnprocessableEntity());
        }

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAuth() throws Exception {
            mockMvc.perform(post("/api/v1/organizations/{orgId}/webhooks", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}/webhooks")
    class Listar {

        @Test
        @DisplayName("deve listar webhooks da organização")
        void deveListarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("owner@test.com"));
            UUID orgId = criarOrganizacao("empresa-wh-list", cookies);
            criarWebhook(orgId, "wh-1", cookies);
            criarWebhook(orgId, "wh-2", cookies);

            mockMvc.perform(get("/api/v1/organizations/{orgId}/webhooks", orgId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/organizations/{orgId}/webhooks/{webhookId}")
    class Deletar {

        @Test
        @DisplayName("deve excluir webhook com sucesso")
        void deveDeletarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("owner@test.com"));
            UUID orgId = criarOrganizacao("empresa-wh-del", cookies);
            UUID webhookId = criarWebhook(orgId, "wh-del", cookies);

            mockMvc.perform(delete("/api/v1/organizations/{orgId}/webhooks/{webhookId}",
                    orgId, webhookId).cookie(cookies))
                .andExpect(status().isOk());

            assertThat(webhookRepository.count()).isZero();
        }
    }

    // --- helpers ---

    private User criarUsuarioAtivo(String email) {
        return userRepository.save(User.builder()
            .email(email)
            .emailNormalized(email.toLowerCase())
            .passwordHash(passwordEncoder.encode("Senha@123"))
            .firstName("Test")
            .lastName("User")
            .status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now().minus(1, ChronoUnit.DAYS))
            .build());
    }

    private Cookie[] fazerLogin(User user) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new LoginRequest(user.getEmail(), "Senha@123"))))
            .andExpect(status().isOk())
            .andReturn();
        return result.getResponse().getCookies();
    }

    private UUID criarOrganizacao(String slug, Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/organizations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new CreateOrganizationRequest("Empresa " + slug, slug, null, null)))
                .cookie(cookies))
            .andReturn();
        return UUID.fromString(objectMapper.readTree(
            result.getResponse().getContentAsString()).at("/data/id").asText());
    }

    private UUID criarWebhook(UUID orgId, String nome, Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/organizations/{orgId}/webhooks", orgId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateWebhookRequest(
                    nome, "https://example.com/hooks/" + nome,
                    List.of(WebhookEventType.TASK_CREATED), null)))
                .cookie(cookies))
            .andReturn();
        return UUID.fromString(objectMapper.readTree(
            result.getResponse().getContentAsString()).at("/data/id").asText());
    }
}
