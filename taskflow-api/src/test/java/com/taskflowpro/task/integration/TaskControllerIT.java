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
import com.taskflowpro.task.application.dto.request.CreateTaskRequest;
import com.taskflowpro.task.application.dto.request.UpdateTaskRequest;
import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;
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

@DisplayName("TaskController — Integração")
class TaskControllerIT extends AbstractIntegrationTest {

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
    @DisplayName("POST /api/v1/organizations/{orgId}/projects/{projectId}/tasks")
    class Criar {

        @Test
        @DisplayName("deve criar tarefa com dados válidos")
        void deveCriarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-task", cookies);
            UUID projectId = criarProjeto(orgId, "projeto-task", cookies);

            CreateTaskRequest req = new CreateTaskRequest(
                "Implementar login", null, TaskPriority.HIGH, null, null, null, null);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects/{projectId}/tasks",
                    orgId, projectId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.title").value("Implementar login"))
                .andExpect(jsonPath("$.data.priority").value("HIGH"));

            assertThat(taskRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("deve retornar 422 para título vazio")
        void deveRetornar422TituloVazio() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-422t", cookies);
            UUID projectId = criarProjeto(orgId, "proj-422t", cookies);

            CreateTaskRequest req = new CreateTaskRequest(
                "", null, null, null, null, null, null);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects/{projectId}/tasks",
                    orgId, projectId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isUnprocessableEntity());
        }

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAuth() throws Exception {
            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects/{projectId}/tasks",
                UUID.randomUUID(), UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}/projects/{projectId}/tasks")
    class Listar {

        @Test
        @DisplayName("deve listar tarefas do projeto")
        void deveListarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-list-t", cookies);
            UUID projectId = criarProjeto(orgId, "proj-list-t", cookies);
            criarTarefa(orgId, projectId, "Tarefa 1", cookies);
            criarTarefa(orgId, projectId, "Tarefa 2", cookies);

            mockMvc.perform(get("/api/v1/organizations/{orgId}/projects/{projectId}/tasks",
                    orgId, projectId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}/projects/{projectId}/tasks/{taskId}")
    class BuscarPorId {

        @Test
        @DisplayName("deve retornar tarefa por ID")
        void deveBuscarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-find-t", cookies);
            UUID projectId = criarProjeto(orgId, "proj-find-t", cookies);
            UUID taskId = criarTarefa(orgId, projectId, "Tarefa Find", cookies);

            mockMvc.perform(get("/api/v1/organizations/{orgId}/projects/{projectId}/tasks/{taskId}",
                    orgId, projectId, taskId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(taskId.toString()));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/organizations/{orgId}/projects/{projectId}/tasks/{taskId}")
    class Atualizar {

        @Test
        @DisplayName("deve atualizar status da tarefa")
        void deveAtualizarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-upd-t", cookies);
            UUID projectId = criarProjeto(orgId, "proj-upd-t", cookies);
            UUID taskId = criarTarefa(orgId, projectId, "Tarefa Upd", cookies);

            UpdateTaskRequest req = new UpdateTaskRequest(
                "Tarefa Atualizada", null, TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM,
                null, null, null, null);

            mockMvc.perform(put("/api/v1/organizations/{orgId}/projects/{projectId}/tasks/{taskId}",
                    orgId, projectId, taskId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/organizations/{orgId}/projects/{projectId}/tasks/{taskId}")
    class Deletar {

        @Test
        @DisplayName("deve excluir tarefa com sucesso")
        void deveDeletarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-del-t", cookies);
            UUID projectId = criarProjeto(orgId, "proj-del-t", cookies);
            UUID taskId = criarTarefa(orgId, projectId, "Tarefa Del", cookies);

            mockMvc.perform(delete("/api/v1/organizations/{orgId}/projects/{projectId}/tasks/{taskId}",
                    orgId, projectId, taskId).cookie(cookies))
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
            .andExpect(status().isCreated())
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
            .andExpect(status().isCreated())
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
            .andExpect(status().isCreated())
            .andReturn();
        return UUID.fromString(objectMapper.readTree(
            result.getResponse().getContentAsString()).at("/data/id").asText());
    }
}
