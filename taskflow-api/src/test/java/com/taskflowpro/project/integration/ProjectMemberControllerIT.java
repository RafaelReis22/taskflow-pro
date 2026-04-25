package com.taskflowpro.project.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.infrastructure.persistence.EmailVerificationJpaRepository;
import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationJpaRepository;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationMemberJpaRepository;
import com.taskflowpro.project.application.dto.request.AddProjectMemberRequest;
import com.taskflowpro.project.application.dto.request.CreateProjectRequest;
import com.taskflowpro.project.domain.enums.ProjectMemberRole;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
import com.taskflowpro.project.infrastructure.persistence.LabelJpaRepository;
import com.taskflowpro.project.infrastructure.persistence.ProjectJpaRepository;
import com.taskflowpro.project.infrastructure.persistence.ProjectMemberJpaRepository;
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

@DisplayName("ProjectMemberController — Integração")
class ProjectMemberControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired EmailVerificationJpaRepository emailVerificationRepository;
    @Autowired OrganizationMemberJpaRepository orgMemberRepository;
    @Autowired OrganizationJpaRepository organizationRepository;
    @Autowired ProjectMemberJpaRepository projectMemberRepository;
    @Autowired ProjectJpaRepository projectRepository;
    @Autowired LabelJpaRepository labelRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void limparBanco() {
        labelRepository.deleteAll();
        projectMemberRepository.deleteAll();
        projectRepository.deleteAll();
        orgMemberRepository.deleteAll();
        organizationRepository.deleteAll();
        emailVerificationRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}/projects/{projectId}/members")
    class ListarMembros {

        @Test
        @DisplayName("deve listar membros do projeto — owner é o único inicial")
        void deveListarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("owner@test.com"));
            UUID orgId = criarOrganizacao("empresa-pm", cookies);
            UUID projectId = criarProjeto(orgId, "proj-pm", cookies);

            mockMvc.perform(get("/api/v1/organizations/{orgId}/projects/{projectId}/members",
                    orgId, projectId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(1));
        }

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAuth() throws Exception {
            mockMvc.perform(get("/api/v1/organizations/{orgId}/projects/{projectId}/members",
                UUID.randomUUID(), UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/organizations/{orgId}/projects/{projectId}/members")
    class AdicionarMembro {

        @Test
        @DisplayName("deve adicionar membro ao projeto com sucesso")
        void deveAdicionarComSucesso() throws Exception {
            User owner = criarUsuarioAtivo("owner@test.com");
            User membro = criarUsuarioAtivo("member@test.com");
            Cookie[] cookiesOwner = fazerLogin(owner);
            UUID orgId = criarOrganizacao("empresa-pm-add", cookiesOwner);

            // adicionar o membro à org primeiro
            mockMvc.perform(post("/api/v1/organizations/{orgId}/members", orgId)
                    .param("targetUserId", membro.getId().toString())
                    .param("role", "MEMBER")
                    .cookie(cookiesOwner))
                .andExpect(status().isOk());

            UUID projectId = criarProjeto(orgId, "proj-pm-add", cookiesOwner);

            AddProjectMemberRequest req = new AddProjectMemberRequest(
                membro.getId(), ProjectMemberRole.CONTRIBUTOR);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects/{projectId}/members",
                    orgId, projectId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookiesOwner))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.role").value("CONTRIBUTOR"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/.../members/{targetUserId}")
    class RemoverMembro {

        @Test
        @DisplayName("deve remover membro do projeto")
        void deveRemoverComSucesso() throws Exception {
            User owner = criarUsuarioAtivo("owner@test.com");
            User membro = criarUsuarioAtivo("member@test.com");
            Cookie[] cookiesOwner = fazerLogin(owner);
            UUID orgId = criarOrganizacao("empresa-pm-del", cookiesOwner);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/members", orgId)
                    .param("targetUserId", membro.getId().toString())
                    .param("role", "MEMBER")
                    .cookie(cookiesOwner))
                .andExpect(status().isOk());

            UUID projectId = criarProjeto(orgId, "proj-pm-del", cookiesOwner);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects/{projectId}/members",
                    orgId, projectId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                        new AddProjectMemberRequest(membro.getId(), ProjectMemberRole.CONTRIBUTOR)))
                    .cookie(cookiesOwner))
                .andExpect(status().isCreated());

            mockMvc.perform(delete("/api/v1/organizations/{orgId}/projects/{projectId}/members/{targetUserId}",
                    orgId, projectId, membro.getId()).cookie(cookiesOwner))
                .andExpect(status().isOk());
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

    private UUID criarProjeto(UUID orgId, String slug, Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/organizations/{orgId}/projects", orgId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new CreateProjectRequest("Proj " + slug, slug, null, ProjectVisibility.PRIVATE)))
                .cookie(cookies))
            .andReturn();
        return UUID.fromString(objectMapper.readTree(
            result.getResponse().getContentAsString()).at("/data/id").asText());
    }
}
