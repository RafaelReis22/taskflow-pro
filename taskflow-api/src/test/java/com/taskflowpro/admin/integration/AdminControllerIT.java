package com.taskflowpro.admin.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationJpaRepository;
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
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("AdminController — Integração")
class AdminControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired OrganizationJpaRepository organizationRepository;
    @Autowired SubscriptionRepository subscriptionRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Nested
    @DisplayName("GET /api/v1/admin/metrics")
    class Metrics {

        @Test
        @DisplayName("deve retornar 403 para usuário comum")
        void deveNegarAcessoParaUsuarioComum() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("comum@test.com", false));

            mockMvc.perform(get("/api/v1/admin/metrics").cookie(cookies))
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("deve retornar métricas para system admin")
        void deveRetornarMetricasParaSystemAdmin() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("admin@test.com", true));
            UUID orgId = criarOrganizacao("empresa-admin", cookies);

            subscriptionRepository.findByOrganizationId(orgId).ifPresent(sub ->
                subscriptionRepository.save(sub.withPlan(PlanTier.PRO, SubscriptionStatus.ACTIVE)));

            mockMvc.perform(get("/api/v1/admin/metrics").cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalUsers").isNumber())
                .andExpect(jsonPath("$.data.totalOrganizations").isNumber())
                .andExpect(jsonPath("$.data.estimatedMrr").isNumber())
                .andExpect(jsonPath("$.data.planDistribution.PRO").isNumber());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/admin/organizations")
    class Organizations {

        @Test
        @DisplayName("deve retornar 403 para usuário comum")
        void deveNegarAcessoParaUsuarioComum() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("comum2@test.com", false));

            mockMvc.perform(get("/api/v1/admin/organizations").cookie(cookies))
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("deve listar organizações para system admin")
        void deveListarOrganizacoesParaSystemAdmin() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("admin2@test.com", true));
            criarOrganizacao("empresa-list-admin", cookies);

            mockMvc.perform(get("/api/v1/admin/organizations").cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
        }
    }

    private User criarUsuarioAtivo(String email, boolean systemAdmin) {
        return userRepository.save(User.builder()
            .email(email)
            .emailNormalized(email.toLowerCase())
            .passwordHash(passwordEncoder.encode("Senha@123"))
            .firstName("Test")
            .lastName("User")
            .status(UserStatus.ACTIVE)
            .isSystemAdmin(systemAdmin)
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
}
