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
import com.taskflowpro.project.application.dto.request.UpdateProjectRequest;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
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

@DisplayName("ProjectController — Integração")
class ProjectControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired EmailVerificationJpaRepository emailVerificationRepository;
    @Autowired OrganizationMemberJpaRepository orgMemberRepository;
    @Autowired OrganizationJpaRepository organizationRepository;
    @Autowired ProjectMemberJpaRepository projectMemberRepository;
    @Autowired ProjectJpaRepository projectRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void limparBanco() {
        projectMemberRepository.deleteAll();
        projectRepository.deleteAll();
        orgMemberRepository.deleteAll();
        organizationRepository.deleteAll();
        emailVerificationRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Nested
    @DisplayName("POST /api/v1/organizations/{orgId}/projects")
    class Criar {

        @Test
        @DisplayName("deve criar projeto com dados válidos")
        void deveCriarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-proj", cookies);

            CreateProjectRequest req = new CreateProjectRequest(
                "Projeto Alpha", "projeto-alpha", "Descrição do projeto", ProjectVisibility.PRIVATE);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects", orgId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Projeto Alpha"))
                .andExpect(jsonPath("$.data.slug").value("projeto-alpha"));

            assertThat(projectRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("deve retornar 422 para nome faltando")
        void deveRetornar422NomeFaltando() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-422", cookies);

            CreateProjectRequest req = new CreateProjectRequest(
                "", "projeto-sem-nome", null, ProjectVisibility.PRIVATE);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects", orgId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isUnprocessableEntity());
        }

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAuth() throws Exception {
            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}/projects")
    class Listar {

        @Test
        @DisplayName("deve listar projetos da organização")
        void deveListarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-list", cookies);
            criarProjeto(orgId, "projeto-list-1", cookies);
            criarProjeto(orgId, "projeto-list-2", cookies);

            mockMvc.perform(get("/api/v1/organizations/{orgId}/projects", orgId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}/projects/{projectId}")
    class BuscarPorId {

        @Test
        @DisplayName("deve retornar projeto por ID")
        void deveBuscarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-find", cookies);
            UUID projectId = criarProjeto(orgId, "projeto-find", cookies);

            mockMvc.perform(get("/api/v1/organizations/{orgId}/projects/{projectId}", orgId, projectId)
                    .cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(projectId.toString()));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/organizations/{orgId}/projects/{projectId}")
    class Atualizar {

        @Test
        @DisplayName("deve atualizar projeto com sucesso")
        void deveAtualizarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-upd", cookies);
            UUID projectId = criarProjeto(orgId, "projeto-upd", cookies);

            UpdateProjectRequest req = new UpdateProjectRequest(
                "Projeto Atualizado", null, null, null, null);

            mockMvc.perform(put("/api/v1/organizations/{orgId}/projects/{projectId}", orgId, projectId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Projeto Atualizado"));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/organizations/{orgId}/projects/{projectId}/archive")
    class Arquivar {

        @Test
        @DisplayName("deve arquivar e restaurar projeto")
        void deveArquivarERestaurar() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-archive", cookies);
            UUID projectId = criarProjeto(orgId, "projeto-archive", cookies);

            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects/{projectId}/archive",
                    orgId, projectId).cookie(cookies))
                .andExpect(status().isOk());

            mockMvc.perform(post("/api/v1/organizations/{orgId}/projects/{projectId}/restore",
                    orgId, projectId).cookie(cookies))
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
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(json.at("/data/id").asText());
    }

    private UUID criarProjeto(UUID orgId, String slug, Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/organizations/{orgId}/projects", orgId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new CreateProjectRequest("Projeto " + slug, slug, null, ProjectVisibility.PRIVATE)))
                .cookie(cookies))
            .andExpect(status().isCreated())
            .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(json.at("/data/id").asText());
    }
}
