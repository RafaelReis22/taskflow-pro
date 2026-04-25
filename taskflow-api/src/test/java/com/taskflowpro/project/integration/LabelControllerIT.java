package com.taskflowpro.project.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.infrastructure.persistence.EmailVerificationJpaRepository;
import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationJpaRepository;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationMemberJpaRepository;
import com.taskflowpro.project.application.dto.request.CreateProjectRequest;
import com.taskflowpro.project.application.dto.request.LabelRequest;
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

@DisplayName("LabelController — Integração")
class LabelControllerIT extends AbstractIntegrationTest {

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
    @DisplayName("POST /api/v1/organizations/{orgId}/projects/{projectId}/labels")
    class Criar {

        @Test
        @DisplayName("deve criar label com dados válidos")
        void deveCriarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-lbl", cookies);
            UUID projectId = criarProjeto(orgId, "proj-lbl", cookies);

            LabelRequest req = new LabelRequest("Bug", "#ef4444");

            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects/{projectId}/labels",
                    orgId, projectId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Bug"))
                .andExpect(jsonPath("$.data.color").value("#ef4444"));

            assertThat(labelRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("deve retornar 422 para cor inválida")
        void deveRetornar422CorInvalida() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-lbl-422", cookies);
            UUID projectId = criarProjeto(orgId, "proj-lbl-422", cookies);

            LabelRequest req = new LabelRequest("Urgente", "vermelho");

            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects/{projectId}/labels",
                    orgId, projectId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isUnprocessableEntity());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}/projects/{projectId}/labels")
    class Listar {

        @Test
        @DisplayName("deve listar labels do projeto")
        void deveListarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-lbl-list", cookies);
            UUID projectId = criarProjeto(orgId, "proj-lbl-list", cookies);
            criarLabel(orgId, projectId, "Bug", "#ef4444", cookies);
            criarLabel(orgId, projectId, "Feature", "#6366f1", cookies);

            mockMvc.perform(get("/api/v1/organizations/{orgId}/projects/{projectId}/labels",
                    orgId, projectId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/.../labels/{labelId}")
    class Atualizar {

        @Test
        @DisplayName("deve atualizar label com sucesso")
        void deveAtualizarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-lbl-upd", cookies);
            UUID projectId = criarProjeto(orgId, "proj-lbl-upd", cookies);
            UUID labelId = criarLabel(orgId, projectId, "Original", "#000000", cookies);

            LabelRequest req = new LabelRequest("Atualizado", "#22c55e");

            mockMvc.perform(put("/api/v1/organizations/{orgId}/projects/{projectId}/labels/{labelId}",
                    orgId, projectId, labelId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Atualizado"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/.../labels/{labelId}")
    class Deletar {

        @Test
        @DisplayName("deve excluir label com sucesso")
        void deveDeletarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-lbl-del", cookies);
            UUID projectId = criarProjeto(orgId, "proj-lbl-del", cookies);
            UUID labelId = criarLabel(orgId, projectId, "Para Deletar", "#ff0000", cookies);

            mockMvc.perform(delete("/api/v1/organizations/{orgId}/projects/{projectId}/labels/{labelId}",
                    orgId, projectId, labelId).cookie(cookies))
                .andExpect(status().isOk());

            assertThat(labelRepository.count()).isZero();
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

    private UUID criarLabel(UUID orgId, UUID projectId, String nome, String cor,
            Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(
                post("/api/v1/organizations/{orgId}/projects/{projectId}/labels", orgId, projectId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new LabelRequest(nome, cor)))
                    .cookie(cookies))
            .andReturn();
        return UUID.fromString(objectMapper.readTree(
            result.getResponse().getContentAsString()).at("/data/id").asText());
    }
}
