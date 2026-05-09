package com.taskflowpro.auth.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.application.dto.request.RegisterRequest;
import com.taskflowpro.auth.infrastructure.persistence.EmailVerificationJpaRepository;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import com.taskflowpro.user.infrastructure.persistence.UserJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("AuthController — Integração")
class AuthControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired EmailVerificationJpaRepository emailVerificationRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired PlatformTransactionManager transactionManager;

    @BeforeEach
    void limparBanco() {
        new TransactionTemplate(transactionManager).execute(status -> {
            jdbcTemplate.execute(
                "TRUNCATE TABLE webhook_deliveries, webhooks, exports, attachments, " +
                "task_comments, task_assignees, tasks, labels, " +
                "project_members, projects, invitations, " +
                "organization_members, activity_logs, organizations, " +
                "notifications, audit_logs, refresh_tokens, password_reset_tokens, " +
                "email_verification_tokens, users RESTART IDENTITY CASCADE"
            );
            return null;
        });
    }

    @Nested
    @DisplayName("POST /api/v1/auth/register")
    class Register {

        @Test
        @DisplayName("deve registrar novo usuário com dados válidos")
        void deveRegistrarComSucesso() throws Exception {
            RegisterRequest request = new RegisterRequest(
                "João", "Silva", "joao@example.com", "Senha@123");

            mockMvc.perform(post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.message").exists());

            assertThat(userRepository.findByEmailNormalized("joao@example.com")).isPresent();
        }

        @Test
        @DisplayName("deve retornar 409 para e-mail duplicado")
        void deveRetornar409EmailDuplicado() throws Exception {
            criarUsuarioAtivo("joao@example.com");

            RegisterRequest request = new RegisterRequest(
                "João", "Silva", "joao@example.com", "Senha@123");

            mockMvc.perform(post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("deve retornar 422 para senha fraca")
        void deveRetornar422SenhaFraca() throws Exception {
            RegisterRequest request = new RegisterRequest(
                "João", "Silva", "joao@example.com", "senha123");

            mockMvc.perform(post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
        }

        @Test
        @DisplayName("deve retornar 422 para e-mail inválido")
        void deveRetornar422EmailInvalido() throws Exception {
            RegisterRequest request = new RegisterRequest(
                "João", "Silva", "email-invalido", "Senha@123");

            mockMvc.perform(post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/login")
    class Login {

        @Test
        @DisplayName("deve autenticar usuário ativo com credenciais válidas")
        void deveAutenticarComSucesso() throws Exception {
            criarUsuarioAtivo("joao@example.com");

            LoginRequest request = new LoginRequest("joao@example.com", "Senha@123");

            MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("joao@example.com"))
                .andReturn();

            String setCookie = result.getResponse().getHeader("Set-Cookie");
            assertThat(setCookie).isNotNull();
        }

        @Test
        @DisplayName("deve retornar 401 para credenciais inválidas")
        void deveRetornar401CredenciaisInvalidas() throws Exception {
            criarUsuarioAtivo("joao@example.com");

            LoginRequest request = new LoginRequest("joao@example.com", "senha-errada-123");

            mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("deve retornar 403 para usuário com e-mail não verificado")
        void deveRetornar403EmailNaoVerificado() throws Exception {
            criarUsuarioPendente("pendente@example.com");

            LoginRequest request = new LoginRequest("pendente@example.com", "Senha@123");

            mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("deve retornar 401 para usuário inexistente")
        void deveRetornar401UsuarioNaoEncontrado() throws Exception {
            LoginRequest request = new LoginRequest("naoexiste@example.com", "Senha@123");

            mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/logout")
    class Logout {

        @Test
        @DisplayName("deve encerrar sessão com sucesso")
        void deveEncerrarSessaoComSucesso() throws Exception {
            mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.message").exists());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/auth/verify-email")
    class VerifyEmail {

        @Test
        @DisplayName("deve retornar 400 para token inválido")
        void deveRetornar400TokenInvalido() throws Exception {
            mockMvc.perform(get("/api/v1/auth/verify-email")
                    .param("token", "token-invalido"))
                .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/forgot-password")
    class ForgotPassword {

        @Test
        @DisplayName("deve retornar resposta genérica para qualquer e-mail")
        void deveRetornarRespostaGenerica() throws Exception {
            mockMvc.perform(post("/api/v1/auth/forgot-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                        new com.taskflowpro.auth.application.dto.request.ForgotPasswordRequest(
                            "qualquer@example.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.message").exists());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/auth/me")
    class Me {

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAutenticacao() throws Exception {
            mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
        }
    }

    private User criarUsuarioAtivo(String email) {
        User user = User.builder()
            .email(email)
            .emailNormalized(email.toLowerCase())
            .passwordHash(passwordEncoder.encode("Senha@123"))
            .firstName("João")
            .lastName("Silva")
            .status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now().minus(1, ChronoUnit.DAYS))
            .build();
        return userRepository.save(user);
    }

    private User criarUsuarioPendente(String email) {
        User user = User.builder()
            .email(email)
            .emailNormalized(email.toLowerCase())
            .passwordHash(passwordEncoder.encode("Senha@123"))
            .firstName("Pendente")
            .lastName("Silva")
            .status(UserStatus.PENDING_VERIFICATION)
            .build();
        return userRepository.save(user);
    }
}
