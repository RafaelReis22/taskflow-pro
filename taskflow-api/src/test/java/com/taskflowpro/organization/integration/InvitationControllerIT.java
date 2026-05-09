package com.taskflowpro.organization.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.infrastructure.persistence.EmailVerificationJpaRepository;
import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.application.dto.request.InviteMemberRequest;
import com.taskflowpro.organization.domain.enums.InvitationStatus;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.organization.infrastructure.persistence.InvitationJpaRepository;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationJpaRepository;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationMemberJpaRepository;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import com.taskflowpro.user.infrastructure.persistence.UserJpaRepository;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("InvitationController — Integração")
class InvitationControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired EmailVerificationJpaRepository emailVerificationRepository;
    @Autowired OrganizationMemberJpaRepository orgMemberRepository;
    @Autowired OrganizationJpaRepository organizationRepository;
    @Autowired InvitationJpaRepository invitationRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void limparBanco() {
        invitationRepository.deleteAll();
        orgMemberRepository.deleteAll();
        organizationRepository.deleteAll();
        emailVerificationRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Nested
    @DisplayName("POST /api/v1/organizations/{orgId}/invitations")
    class Convidar {

        @Test
        @DisplayName("deve criar convite com sucesso")
        void deveCriarConviteComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("owner@test.com"));
            UUID orgId = criarOrganizacao("empresa-inv", cookies);

            InviteMemberRequest req = new InviteMemberRequest(
                "novo@example.com", OrganizationMemberRole.MEMBER);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/invitations", orgId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value("novo@example.com"));

            assertThat(invitationRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("deve retornar 422 para e-mail inválido")
        void deveRetornar422EmailInvalido() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("owner@test.com"));
            UUID orgId = criarOrganizacao("empresa-inv-422", cookies);

            InviteMemberRequest req = new InviteMemberRequest(
                "email-invalido", OrganizationMemberRole.MEMBER);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/invitations", orgId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isUnprocessableEntity());
        }

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAuth() throws Exception {
            mockMvc.perform(post("/api/v1/organizations/{orgId}/invitations", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}/invitations")
    class ListarConvites {

        @Test
        @DisplayName("deve listar convites pendentes")
        void deveListarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("owner@test.com"));
            UUID orgId = criarOrganizacao("empresa-inv-list", cookies);

            criarConvite(orgId, "membro1@test.com", cookies);
            criarConvite(orgId, "membro2@test.com", cookies);

            mockMvc.perform(get("/api/v1/organizations/{orgId}/invitations", orgId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/organizations/{orgId}/invitations/{invitationId}")
    class CancelarConvite {

        @Test
        @DisplayName("deve cancelar convite pendente")
        void deveCancelarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("owner@test.com"));
            UUID orgId = criarOrganizacao("empresa-inv-del", cookies);
            UUID invitationId = criarConvite(orgId, "cancelar@test.com", cookies);

            mockMvc.perform(delete("/api/v1/organizations/{orgId}/invitations/{invitationId}",
                    orgId, invitationId).cookie(cookies))
                .andExpect(status().isOk());

            assertThat(invitationRepository.findAll())
                .hasSize(1)
                .allSatisfy(i -> assertThat(i.getStatus()).isEqualTo(InvitationStatus.CANCELLED));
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

    private UUID criarConvite(UUID orgId, String email, Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/organizations/{orgId}/invitations", orgId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new InviteMemberRequest(email, OrganizationMemberRole.MEMBER)))
                .cookie(cookies))
            .andReturn();
        return UUID.fromString(objectMapper.readTree(
            result.getResponse().getContentAsString()).at("/data/id").asText());
    }
}
