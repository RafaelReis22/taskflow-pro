package com.taskflowpro.task.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.infrastructure.persistence.EmailVerificationJpaRepository;
import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationJpaRepository;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationMemberJpaRepository;
import com.taskflowpro.project.application.dto.request.CreateProjectRequest;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
import com.taskflowpro.project.infrastructure.persistence.ProjectJpaRepository;
import com.taskflowpro.project.infrastructure.persistence.ProjectMemberJpaRepository;
import com.taskflowpro.task.application.dto.request.CreateCommentRequest;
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
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("TaskCommentController — Integração")
class TaskCommentControllerIT extends AbstractIntegrationTest {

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
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void limparBanco() {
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
    @DisplayName("POST /api/v1/organizations/{orgId}/projects/{projectId}/tasks/{taskId}/comments")
    class AdicionarComentario {

        @Test
        @DisplayName("deve adicionar comentário com sucesso")
        void deveAdicionarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-cmt", cookies);
            UUID projectId = criarProjeto(orgId, "proj-cmt", cookies);
            UUID taskId = criarTarefa(orgId, projectId, "Tarefa com comentário", cookies);

            CreateCommentRequest req = new CreateCommentRequest("Ótimo progresso!");

            mockMvc.perform(post("/api/v1/organizations/{o}/projects/{p}/tasks/{t}/comments",
                    orgId, projectId, taskId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.content").value("Ótimo progresso!"));

            assertThat(taskCommentRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("deve retornar 422 para conteúdo vazio")
        void deveRetornar422ConteudoVazio() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-cmt-422", cookies);
            UUID projectId = criarProjeto(orgId, "proj-cmt-422", cookies);
            UUID taskId = criarTarefa(orgId, projectId, "Tarefa 422", cookies);

            CreateCommentRequest req = new CreateCommentRequest("");

            mockMvc.perform(post("/api/v1/organizations/{o}/projects/{p}/tasks/{t}/comments",
                    orgId, projectId, taskId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isUnprocessableEntity());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}/projects/{projectId}/tasks/{taskId}/comments")
    class ListarComentarios {

        @Test
        @DisplayName("deve listar comentários da tarefa")
        void deveListarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-cmt-list", cookies);
            UUID projectId = criarProjeto(orgId, "proj-cmt-list", cookies);
            UUID taskId = criarTarefa(orgId, projectId, "Tarefa Lista", cookies);

            adicionarComentario(orgId, projectId, taskId, "Comentário 1", cookies);
            adicionarComentario(orgId, projectId, taskId, "Comentário 2", cookies);

            mockMvc.perform(get("/api/v1/organizations/{o}/projects/{p}/tasks/{t}/comments",
                    orgId, projectId, taskId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2));
        }

        @Test
        @DisplayName("deve retornar lista vazia sem comentários")
        void deveRetornarListaVazia() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-cmt-empty", cookies);
            UUID projectId = criarProjeto(orgId, "proj-cmt-empty", cookies);
            UUID taskId = criarTarefa(orgId, projectId, "Tarefa Vazia", cookies);

            mockMvc.perform(get("/api/v1/organizations/{o}/projects/{p}/tasks/{t}/comments",
                    orgId, projectId, taskId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/.../comments/{commentId}")
    class DeletarComentario {

        @Test
        @DisplayName("deve excluir comentário com sucesso")
        void deveDeletarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-cmt-del", cookies);
            UUID projectId = criarProjeto(orgId, "proj-cmt-del", cookies);
            UUID taskId = criarTarefa(orgId, projectId, "Tarefa Del Cmt", cookies);
            UUID commentId = adicionarComentario(orgId, projectId, taskId, "Cmt Del", cookies);

            mockMvc.perform(delete("/api/v1/organizations/{o}/projects/{p}/tasks/{t}/comments/{c}",
                    orgId, projectId, taskId, commentId).cookie(cookies))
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

    private UUID criarTarefa(UUID orgId, UUID projectId, String titulo, Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(
                post("/api/v1/organizations/{orgId}/projects/{projectId}/tasks", orgId, projectId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                        new CreateTaskRequest(titulo, null, TaskPriority.MEDIUM, null, null, null, null)))
                    .cookie(cookies))
            .andReturn();
        return UUID.fromString(objectMapper.readTree(
            result.getResponse().getContentAsString()).at("/data/id").asText());
    }

    private UUID adicionarComentario(UUID orgId, UUID projectId, UUID taskId,
            String conteudo, Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(
                post("/api/v1/organizations/{o}/projects/{p}/tasks/{t}/comments",
                    orgId, projectId, taskId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new CreateCommentRequest(conteudo)))
                    .cookie(cookies))
            .andReturn();
        return UUID.fromString(objectMapper.readTree(
            result.getResponse().getContentAsString()).at("/data/id").asText());
    }
}
