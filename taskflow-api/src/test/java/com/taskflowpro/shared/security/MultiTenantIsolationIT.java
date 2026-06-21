package com.taskflowpro.shared.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.project.application.dto.request.CreateProjectRequest;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
import com.taskflowpro.task.application.dto.request.CreateTaskRequest;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import com.taskflowpro.user.infrastructure.persistence.UserJpaRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Garante que um usuário autenticado de uma organização não consegue ler ou
 * escrever dados de outra organização à qual não pertence, mesmo tendo um
 * ID válido de recurso obtido por enumeração de UUID.
 */
@DisplayName("Isolamento multi-tenant — organização A não acessa dados da organização B")
class MultiTenantIsolationIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("usuário da org B recebe 403/404 ao acessar projeto da org A")
    void naoAcessaProjetoDeOutraOrg() throws Exception {
        Cookie[] cookiesA = login(criarUsuarioAtivo("dono-a@test.com"));
        UUID orgA = criarOrganizacao("org-a-proj", cookiesA);
        UUID projectA = criarProjeto(orgA, "projeto-a", cookiesA);

        Cookie[] cookiesB = login(criarUsuarioAtivo("dono-b@test.com"));
        criarOrganizacao("org-b-proj", cookiesB);

        mockMvc.perform(get("/api/v1/organizations/{orgId}/projects/{projectId}", orgA, projectA)
                .cookie(cookiesB))
            .andExpect(resultado -> {
                int s = resultado.getResponse().getStatus();
                if (s != 403 && s != 404) {
                    throw new AssertionError("Esperado 403/404, obtido " + s);
                }
            });
    }

    @Test
    @DisplayName("usuário da org B recebe 403/404 ao listar tarefas de projeto da org A")
    void naoListaTarefasDeOutraOrg() throws Exception {
        Cookie[] cookiesA = login(criarUsuarioAtivo("dono-a2@test.com"));
        UUID orgA = criarOrganizacao("org-a-task", cookiesA);
        UUID projectA = criarProjeto(orgA, "projeto-a-task", cookiesA);
        criarTarefa(orgA, projectA, "tarefa-a", cookiesA);

        Cookie[] cookiesB = login(criarUsuarioAtivo("dono-b2@test.com"));
        criarOrganizacao("org-b-task", cookiesB);

        mockMvc.perform(get("/api/v1/organizations/{orgId}/projects/{projectId}/tasks", orgA, projectA)
                .cookie(cookiesB))
            .andExpect(resultado -> {
                int s = resultado.getResponse().getStatus();
                if (s != 403 && s != 404) {
                    throw new AssertionError("Esperado 403/404, obtido " + s);
                }
            });
    }

    @Test
    @DisplayName("usuário da org B recebe 403/404 ao listar membros da org A")
    void naoListaMembrosDeOutraOrg() throws Exception {
        Cookie[] cookiesA = login(criarUsuarioAtivo("dono-a3@test.com"));
        UUID orgA = criarOrganizacao("org-a-mem", cookiesA);

        Cookie[] cookiesB = login(criarUsuarioAtivo("dono-b3@test.com"));
        criarOrganizacao("org-b-mem", cookiesB);

        mockMvc.perform(get("/api/v1/organizations/{orgId}/members", orgA).cookie(cookiesB))
            .andExpect(resultado -> {
                int s = resultado.getResponse().getStatus();
                if (s != 403 && s != 404) {
                    throw new AssertionError("Esperado 403/404, obtido " + s);
                }
            });
    }

    @Test
    @DisplayName("usuário da org B não consegue criar projeto dentro da org A")
    void naoCriaProjetoEmOutraOrg() throws Exception {
        Cookie[] cookiesA = login(criarUsuarioAtivo("dono-a4@test.com"));
        UUID orgA = criarOrganizacao("org-a-write", cookiesA);

        Cookie[] cookiesB = login(criarUsuarioAtivo("dono-b4@test.com"));
        criarOrganizacao("org-b-write", cookiesB);

        CreateProjectRequest req = new CreateProjectRequest(
            "Invasão", "invasao", null, ProjectVisibility.PRIVATE);

        mockMvc.perform(post("/api/v1/organizations/{orgId}/projects", orgA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req))
                .cookie(cookiesB))
            .andExpect(resultado -> {
                int s = resultado.getResponse().getStatus();
                if (s != 403 && s != 404) {
                    throw new AssertionError("Esperado 403/404, obtido " + s);
                }
            });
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

    private Cookie[] login(User user) throws Exception {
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

    private UUID criarTarefa(UUID orgId, UUID projectId, String titulo, Cookie[] cookies) throws Exception {
        MvcResult result = mockMvc.perform(post(
                "/api/v1/organizations/{orgId}/projects/{projectId}/tasks", orgId, projectId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new CreateTaskRequest(titulo, null, null, null, null, null, null)))
                .cookie(cookies))
            .andExpect(status().isCreated())
            .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(json.at("/data/id").asText());
    }
}
