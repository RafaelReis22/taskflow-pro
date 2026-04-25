package com.taskflowpro.export.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.infrastructure.persistence.EmailVerificationJpaRepository;
import com.taskflowpro.export.domain.enums.ExportFormat;
import com.taskflowpro.export.infrastructure.persistence.ExportJpaRepository;
import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationJpaRepository;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationMemberJpaRepository;
import com.taskflowpro.project.application.dto.request.CreateProjectRequest;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
import com.taskflowpro.project.infrastructure.persistence.ProjectJpaRepository;
import com.taskflowpro.project.infrastructure.persistence.ProjectMemberJpaRepository;
import com.taskflowpro.task.infrastructure.persistence.TaskAssigneeJpaRepository;
import com.taskflowpro.task.infrastructure.persistence.TaskCommentJpaRepository;
import com.taskflowpro.task.infrastructure.persistence.TaskJpaRepository;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import com.taskflowpro.user.infrastructure.persistence.UserJpaRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("ExportController — Integração")
class ExportControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired EmailVerificationJpaRepository emailVerificationRepository;
    @Autowired OrganizationMemberJpaRepository orgMemberRepository;
    @Autowired OrganizationJpaRepository organizationRepository;
    @Autowired ProjectMemberJpaRepository projectMemberRepository;
    @Autowired ProjectJpaRepository projectRepository;
    @Autowired TaskAssigneeJpaRepository taskAssigneeRepository;
    @Autowired TaskCommentJpaRepository taskCommentRepository;
    @Autowired TaskJpaRepository taskRepository;
    @Autowired ExportJpaRepository exportRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void limparBanco() {
        exportRepository.deleteAll();
        taskAssigneeRepository.deleteAll();
        taskCommentRepository.deleteAll();
        taskRepository.deleteAll();
        projectMemberRepository.deleteAll();
        projectRepository.deleteAll();
        orgMemberRepository.deleteAll();
        organizationRepository.deleteAll();
        emailVerificationRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Nested
    @DisplayName("POST /api/v1/organizations/{orgId}/projects/{projectId}/exports")
    class SolicitarExport {

        @Test
        @DisplayName("deve solicitar export CSV com sucesso")
        void deveSolicitarCsvComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-exp", cookies);
            UUID projectId = criarProjeto(orgId, "proj-exp", cookies);

            MvcResult result = mockMvc.perform(
                    post("/api/v1/organizations/{orgId}/projects/{projectId}/exports",
                        orgId, projectId)
                        .param("format", "CSV")
                        .cookie(cookies))
                .andExpect(status().isAccepted())
                .andReturn();

            JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
            assertThat(json.at("/id").asText()).isNotBlank();
            assertThat(exportRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("deve solicitar export PDF com sucesso")
        void deveSolicitarPdfComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-exp-pdf", cookies);
            UUID projectId = criarProjeto(orgId, "proj-exp-pdf", cookies);

            mockMvc.perform(
                    post("/api/v1/organizations/{orgId}/projects/{projectId}/exports",
                        orgId, projectId)
                        .param("format", "PDF")
                        .cookie(cookies))
                .andExpect(status().isAccepted());
        }

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAuth() throws Exception {
            mockMvc.perform(post("/api/v1/organizations/{o}/projects/{p}/exports",
                UUID.randomUUID(), UUID.randomUUID()).param("format", "CSV"))
                .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}/projects/{projectId}/exports")
    class ListarExports {

        @Test
        @DisplayName("deve listar exports do usuário")
        void deveListarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-exp-list", cookies);
            UUID projectId = criarProjeto(orgId, "proj-exp-list", cookies);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects/{projectId}/exports",
                    orgId, projectId).param("format", "CSV").cookie(cookies))
                .andExpect(status().isAccepted());

            mockMvc.perform(get("/api/v1/organizations/{orgId}/projects/{projectId}/exports",
                    orgId, projectId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/.../exports/{exportId}")
    class StatusExport {

        @Test
        @DisplayName("deve retornar status do export")
        void deveRetornarStatusComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-exp-status", cookies);
            UUID projectId = criarProjeto(orgId, "proj-exp-status", cookies);

            MvcResult created = mockMvc.perform(
                    post("/api/v1/organizations/{orgId}/projects/{projectId}/exports",
                        orgId, projectId).param("format", "CSV").cookie(cookies))
                .andReturn();

            String exportId = objectMapper.readTree(
                created.getResponse().getContentAsString()).at("/id").asText();

            mockMvc.perform(get("/api/v1/organizations/{orgId}/projects/{projectId}/exports/{exportId}",
                    orgId, projectId, exportId).cookie(cookies))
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
            .andReturn();
        return UUID.fromString(objectMapper.readTree(
            result.getResponse().getContentAsString()).at("/data/id").asText());
    }

    private UUID criarProjeto(UUID orgId, String slug, Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(
                post("/api/v1/organizations/{orgId}/projects", orgId)
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                        new CreateProjectRequest("Proj " + slug, slug, null, ProjectVisibility.PRIVATE)))
                    .cookie(cookies))
            .andReturn();
        return UUID.fromString(objectMapper.readTree(
            result.getResponse().getContentAsString()).at("/data/id").asText());
    }
}
