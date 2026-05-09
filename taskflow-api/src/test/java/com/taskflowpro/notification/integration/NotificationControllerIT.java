package com.taskflowpro.notification.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.AbstractIntegrationTest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.infrastructure.persistence.EmailVerificationJpaRepository;
import com.taskflowpro.notification.domain.entity.Notification;
import com.taskflowpro.notification.domain.enums.NotificationType;
import com.taskflowpro.notification.infrastructure.persistence.NotificationJpaRepository;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import com.taskflowpro.user.infrastructure.persistence.UserJpaRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("NotificationController — Integração")
class NotificationControllerIT extends AbstractIntegrationTest {

    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userRepository;
    @Autowired EmailVerificationJpaRepository emailVerificationRepository;
    @Autowired NotificationJpaRepository notificationRepository;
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
    @DisplayName("GET /api/v1/notifications")
    class ListarNotificacoes {

        @Test
        @DisplayName("deve listar notificações do usuário")
        void deveListarComSucesso() throws Exception {
            User user = criarUsuarioAtivo("user@test.com");
            criarNotificacao(user.getId(), "Tarefa atribuída a você");
            criarNotificacao(user.getId(), "Novo comentário na tarefa");
            Cookie[] cookies = fazerLogin(user);

            mockMvc.perform(get("/api/v1/notifications").cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2));
        }

        @Test
        @DisplayName("deve retornar lista vazia sem notificações")
        void deveRetornarListaVazia() throws Exception {
            Cookie[] cookies = fazerLogin(criarUsuarioAtivo("user@test.com"));

            mockMvc.perform(get("/api/v1/notifications").cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
        }

        @Test
        @DisplayName("deve retornar 401 sem autenticação")
        void deveRetornar401SemAuth() throws Exception {
            mockMvc.perform(get("/api/v1/notifications"))
                .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/notifications/unread-count")
    class ContarNaoLidas {

        @Test
        @DisplayName("deve retornar contagem de não lidas")
        void deveContarComSucesso() throws Exception {
            User user = criarUsuarioAtivo("user@test.com");
            criarNotificacao(user.getId(), "Notif 1");
            criarNotificacao(user.getId(), "Notif 2");
            Cookie[] cookies = fazerLogin(user);

            mockMvc.perform(get("/api/v1/notifications/unread-count").cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(2));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/notifications/{id}/read")
    class MarcarComoLida {

        @Test
        @DisplayName("deve marcar notificação como lida")
        void deveMarcarComSucesso() throws Exception {
            User user = criarUsuarioAtivo("user@test.com");
            Notification notif = criarNotificacao(user.getId(), "Notif leitura");
            Cookie[] cookies = fazerLogin(user);

            mockMvc.perform(put("/api/v1/notifications/{id}/read", notif.getId()).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.read").value(true));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/notifications/read-all")
    class MarcarTodasComoLidas {

        @Test
        @DisplayName("deve marcar todas as notificações como lidas")
        void deveMarcarTodasComSucesso() throws Exception {
            User user = criarUsuarioAtivo("user@test.com");
            criarNotificacao(user.getId(), "Notif A");
            criarNotificacao(user.getId(), "Notif B");
            Cookie[] cookies = fazerLogin(user);

            mockMvc.perform(put("/api/v1/notifications/read-all").cookie(cookies))
                .andExpect(status().isOk());

            long naoLidas = notificationRepository.findAll().stream()
                .filter(n -> !n.isRead())
                .count();
            assertThat(naoLidas).isZero();
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/notifications/{id}")
    class Deletar {

        @Test
        @DisplayName("deve excluir notificação com sucesso")
        void deveDeletarComSucesso() throws Exception {
            User user = criarUsuarioAtivo("user@test.com");
            Notification notif = criarNotificacao(user.getId(), "Notif a deletar");
            Cookie[] cookies = fazerLogin(user);

            mockMvc.perform(delete("/api/v1/notifications/{id}", notif.getId()).cookie(cookies))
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

    private Notification criarNotificacao(UUID userId, String message) {
        return notificationRepository.save(Notification.builder()
            .userId(userId)
            .type(NotificationType.TASK_ASSIGNED)
            .title("Notificação")
            .message(message)
            .read(false)
            .build());
    }
}
