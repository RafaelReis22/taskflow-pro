package com.taskflowpro.attachment.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.attachment.domain.enums.AttachmentEntityType;
import com.taskflowpro.attachment.infrastructure.persistence.AttachmentJpaRepository;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.infrastructure.persistence.EmailVerificationJpaRepository;
import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationJpaRepository;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationMemberJpaRepository;
import com.taskflowpro.project.application.dto.request.CreateProjectRequest;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
import com.taskflowpro.project.infrastructure.persistence.ProjectJpaRepository;
import com.taskflowpro.project.infrastructure.persistence.ProjectMemberJpaRepository;
import com.taskflowpro.task.application.dto.request.CreateTaskRequest;
import com.taskflowpro.task.domain.enums.TaskPriority;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("AttachmentController — Integração")
class AttachmentControllerIT extends AbstractIntegrationTest {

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
    @Autowired AttachmentJpaRepository attachmentRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void limparBanco() {
        attachmentRepository.deleteAll();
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
    @DisplayName("GET /api/v1/organizations/{orgId}/attachments/{entityType}/{entityId}")
    class ListarAnexos {

        @Test
        @DisplayName("deve listar anexos de uma tarefa — lista vazia inicialmente")
        void deveListarListaVazia() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-att", cookies);
            UUID projectId = criarProjeto(orgId, "proj-att", cookies);
            UUID taskId = criarTarefa(orgId, projectId, "Tarefa com Anexo", cookies);

            mockMvc.perform(get("/api/v1/organizations/{orgId}/attachments/{entityType}/{entityId}",
                    orgId, AttachmentEntityType.TASK, taskId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
        }

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAuth() throws Exception {
            mockMvc.perform(get("/api/v1/organizations/{orgId}/attachments/{entityType}/{entityId}",
                UUID.randomUUID(), AttachmentEntityType.TASK, UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/organizations/{orgId}/attachments/{entityType}/{entityId}")
    class UploadAnexo {

        @Test
        @DisplayName("deve fazer upload de arquivo texto")
        void deveUploadComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-att-up", cookies);
            UUID projectId = criarProjeto(orgId, "proj-att-up", cookies);
            UUID taskId = criarTarefa(orgId, projectId, "Tarefa Upload", cookies);

            MockMultipartFile file = new MockMultipartFile(
                "file", "spec.txt", "text/plain", "conteúdo do arquivo".getBytes());

            mockMvc.perform(multipart("/api/v1/organizations/{orgId}/attachments/{entityType}/{entityId}",
                    orgId, AttachmentEntityType.TASK, taskId)
                    .file(file)
                    .cookie(cookies))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("spec.txt"));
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

    private UUID criarTarefa(UUID orgId, UUID projectId, String titulo, Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(
                post("/api/v1/organizations/{orgId}/projects/{projectId}/tasks", orgId, projectId)
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                        new CreateTaskRequest(titulo, null, TaskPriority.MEDIUM, null, null, null, null)))
                    .cookie(cookies))
            .andReturn();
        return UUID.fromString(objectMapper.readTree(
            result.getResponse().getContentAsString()).at("/data/id").asText());
    }
}
