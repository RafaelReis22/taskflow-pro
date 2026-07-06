package com.taskflowpro.organization.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import com.taskflowpro.user.infrastructure.persistence.UserJpaRepository;
import jakarta.servlet.http.Cookie;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("OrgInviteLinkController — Integração")
class OrgInviteLinkControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Nested
    @DisplayName("GET /api/v1/organizations/{orgId}/invite-link")
    class ObterOuCriar {

        @Test
        @DisplayName("cria o link na primeira chamada e devolve o mesmo depois")
        void criaNaPrimeiraChamadaEReutilizaDepois() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("dono@test.com"));
            UUID orgId = criarOrganizacao("empresa-link", cookies);

            MvcResult primeira = mockMvc.perform(get("/api/v1/organizations/{orgId}/invite-link", orgId)
                    .cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(true))
                .andExpect(jsonPath("$.data.inviteLink").exists())
                .andReturn();

            String linkPrimeiraChamada = objectMapper.readTree(
                primeira.getResponse().getContentAsString()).at("/data/inviteLink").asText();

            MvcResult segunda = mockMvc.perform(get("/api/v1/organizations/{orgId}/invite-link", orgId)
                    .cookie(cookies))
                .andExpect(status().isOk())
                .andReturn();

            String linkSegundaChamada = objectMapper.readTree(
                segunda.getResponse().getContentAsString()).at("/data/inviteLink").asText();

            org.assertj.core.api.Assertions.assertThat(linkSegundaChamada).isEqualTo(linkPrimeiraChamada);
        }

        @Test
        @DisplayName("deve retornar 403 pra membro sem permissão de gerenciar")
        void deveRetornar403ParaMembroSemPermissao() throws Exception {
            Cookie[] cookiesDono = fazerLogin(criarUsuarioAtivo("dono2@test.com"));
            UUID orgId = criarOrganizacao("empresa-link-403", cookiesDono);

            User membro = criarUsuarioAtivo("membro-comum@test.com");
            adicionarMembro(orgId, membro, cookiesDono);
            Cookie[] cookiesMembro = fazerLogin(membro);

            mockMvc.perform(get("/api/v1/organizations/{orgId}/invite-link", orgId)
                    .cookie(cookiesMembro))
                .andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/organizations/{orgId}/invite-link/regenerate")
    class Regenerar {

        @Test
        @DisplayName("gera um link diferente e invalida o anterior")
        void geraLinkDiferenteEInvalidaAnterior() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("dono3@test.com"));
            UUID orgId = criarOrganizacao("empresa-link-regen", cookies);

            MvcResult antes = mockMvc.perform(get("/api/v1/organizations/{orgId}/invite-link", orgId)
                    .cookie(cookies))
                .andReturn();
            String linkAntes = objectMapper.readTree(
                antes.getResponse().getContentAsString()).at("/data/inviteLink").asText();
            String tokenAntes = linkAntes.substring(linkAntes.lastIndexOf('/') + 1);

            MvcResult depois = mockMvc.perform(
                    post("/api/v1/organizations/{orgId}/invite-link/regenerate", orgId).cookie(cookies))
                .andExpect(status().isOk())
                .andReturn();
            String linkDepois = objectMapper.readTree(
                depois.getResponse().getContentAsString()).at("/data/inviteLink").asText();

            org.assertj.core.api.Assertions.assertThat(linkDepois).isNotEqualTo(linkAntes);

            mockMvc.perform(get("/api/v1/join/preview").param("token", tokenAntes))
                .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/organizations/{orgId}/invite-link/enabled")
    class AtivarDesativar {

        @Test
        @DisplayName("desativa o link — preview passa a rejeitar")
        void desativaLinkPreviewRejeita() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("dono4@test.com"));
            UUID orgId = criarOrganizacao("empresa-link-off", cookies);

            MvcResult criado = mockMvc.perform(get("/api/v1/organizations/{orgId}/invite-link", orgId)
                    .cookie(cookies))
                .andReturn();
            String link = objectMapper.readTree(
                criado.getResponse().getContentAsString()).at("/data/inviteLink").asText();
            String token = link.substring(link.lastIndexOf('/') + 1);

            mockMvc.perform(put("/api/v1/organizations/{orgId}/invite-link/enabled", orgId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"enabled\":false}")
                    .cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(false));

            mockMvc.perform(get("/api/v1/join/preview").param("token", token))
                .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/join/accept")
    class Aceitar {

        @Test
        @DisplayName("adiciona o usuário como MEMBER da organização")
        void adicionaUsuarioComoMembro() throws Exception {
            Cookie[] cookiesDono = fazerLogin(criarUsuarioAtivo("dono5@test.com"));
            UUID orgId = criarOrganizacao("empresa-link-join", cookiesDono);

            MvcResult criado = mockMvc.perform(get("/api/v1/organizations/{orgId}/invite-link", orgId)
                    .cookie(cookiesDono))
                .andReturn();
            String link = objectMapper.readTree(
                criado.getResponse().getContentAsString()).at("/data/inviteLink").asText();
            String token = link.substring(link.lastIndexOf('/') + 1);

            Cookie[] cookiesNovato = fazerLogin(criarUsuarioAtivo("novato@test.com"));

            mockMvc.perform(post("/api/v1/join/accept").param("token", token).cookie(cookiesNovato))
                .andExpect(status().isOk());

            mockMvc.perform(get("/api/v1/organizations/{orgId}/members", orgId).cookie(cookiesDono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
        }

        @Test
        @DisplayName("deve rejeitar quando o link foi desativado")
        void deveRejeitarLinkDesativado() throws Exception {
            Cookie[] cookiesDono = fazerLogin(criarUsuarioAtivo("dono6@test.com"));
            UUID orgId = criarOrganizacao("empresa-link-join-off", cookiesDono);

            MvcResult criado = mockMvc.perform(get("/api/v1/organizations/{orgId}/invite-link", orgId)
                    .cookie(cookiesDono))
                .andReturn();
            String link = objectMapper.readTree(
                criado.getResponse().getContentAsString()).at("/data/inviteLink").asText();
            String token = link.substring(link.lastIndexOf('/') + 1);

            mockMvc.perform(put("/api/v1/organizations/{orgId}/invite-link/enabled", orgId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"enabled\":false}")
                    .cookie(cookiesDono))
                .andExpect(status().isOk());

            Cookie[] cookiesNovato = fazerLogin(criarUsuarioAtivo("novato2@test.com"));

            mockMvc.perform(post("/api/v1/join/accept").param("token", token).cookie(cookiesNovato))
                .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("deve rejeitar quando já é membro")
        void deveRejeitarQuandoJaEhMembro() throws Exception {
            Cookie[] cookiesDono = fazerLogin(criarUsuarioAtivo("dono7@test.com"));
            UUID orgId = criarOrganizacao("empresa-link-already", cookiesDono);

            MvcResult criado = mockMvc.perform(get("/api/v1/organizations/{orgId}/invite-link", orgId)
                    .cookie(cookiesDono))
                .andReturn();
            String link = objectMapper.readTree(
                criado.getResponse().getContentAsString()).at("/data/inviteLink").asText();
            String token = link.substring(link.lastIndexOf('/') + 1);

            mockMvc.perform(post("/api/v1/join/accept").param("token", token).cookie(cookiesDono))
                .andExpect(status().isConflict());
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

    private void adicionarMembro(UUID orgId, User membro, Cookie[] cookiesDono) throws Exception {
        mockMvc.perform(post("/api/v1/organizations/{orgId}/members", orgId)
                .param("targetUserId", membro.getId().toString())
                .param("role", "MEMBER")
                .cookie(cookiesDono))
            .andExpect(status().isOk());
    }
}
