package com.taskflowpro.organization.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.infrastructure.persistence.EmailVerificationJpaRepository;
import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.application.dto.request.UpdateOrganizationRequest;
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

@DisplayName("OrganizationController — Integração")
class OrganizationControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired EmailVerificationJpaRepository emailVerificationRepository;
    @Autowired OrganizationMemberJpaRepository orgMemberRepository;
    @Autowired OrganizationJpaRepository organizationRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void limparBanco() {
        orgMemberRepository.deleteAll();
        organizationRepository.deleteAll();
        emailVerificationRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Nested
    @DisplayName("POST /api/v1/organizations")
    class Criar {

        @Test
        @DisplayName("deve criar organização com dados válidos")
        void deveCriarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));

            CreateOrganizationRequest req = new CreateOrganizationRequest(
                "Minha Empresa", "minha-empresa", null, null);

            mockMvc.perform(post("/api/v1/organizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Minha Empresa"))
                .andExpect(jsonPath("$.data.slug").value("minha-empresa"));

            assertThat(organizationRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("deve retornar 422 para slug inválido")
        void deveRetornar422SlugInvalido() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user2@test.com"));

            CreateOrganizationRequest req = new CreateOrganizationRequest(
                "Empresa", "Slug Inválido!", null, null);

            mockMvc.perform(post("/api/v1/organizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isUnprocessableEntity());
        }

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAuth() throws Exception {
            mockMvc.perform(post("/api/v1/organizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"x\",\"slug\":\"x\"}"))
                .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/me")
    class ListarMinhas {

        @Test
        @DisplayName("deve retornar organizações do usuário")
        void deveListarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            criarOrganizacao("empresa-01", cookies);

            mockMvc.perform(get("/api/v1/organizations/me").cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(1));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}")
    class BuscarPorId {

        @Test
        @DisplayName("deve retornar organização por ID")
        void deveBuscarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-busca", cookies);

            mockMvc.perform(get("/api/v1/organizations/{orgId}", orgId).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(orgId.toString()));
        }

        @Test
        @DisplayName("deve retornar 404 para organização inexistente")
        void deveRetornar404NaoEncontrada() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));

            mockMvc.perform(get("/api/v1/organizations/{orgId}", UUID.randomUUID()).cookie(cookies))
                .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/organizations/{orgId}")
    class Atualizar {

        @Test
        @DisplayName("deve atualizar organização com sucesso")
        void deveAtualizarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-update", cookies);

            UpdateOrganizationRequest req = new UpdateOrganizationRequest(
                "Nome Atualizado", null, null);

            mockMvc.perform(put("/api/v1/organizations/{orgId}", orgId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req))
                    .cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Nome Atualizado"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/organizations/{orgId}")
    class Deletar {

        @Test
        @DisplayName("deve excluir organização com sucesso")
        void deveDeletarComSucesso() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));
            UUID orgId = criarOrganizacao("empresa-del", cookies);

            mockMvc.perform(delete("/api/v1/organizations/{orgId}", orgId).cookie(cookies))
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
        CreateOrganizationRequest req = new CreateOrganizationRequest(
            "Empresa " + slug, slug, null, null);
        MvcResult result = mockMvc.perform(post("/api/v1/organizations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req))
                .cookie(cookies))
            .andExpect(status().isCreated())
            .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(json.at("/data/id").asText());
    }
}
