package com.taskflowpro.notification.application.service;

import com.taskflowpro.notification.application.dto.request.CreateNotificationRequest;
import com.taskflowpro.notification.application.dto.response.NotificationResponse;
import com.taskflowpro.notification.application.dto.response.UnreadCountResponse;
import com.taskflowpro.notification.application.port.out.NotificationRepositoryPort;
import com.taskflowpro.notification.application.service.NotificationPublisher;
import com.taskflowpro.notification.domain.entity.Notification;
import com.taskflowpro.notification.domain.enums.NotificationType;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationService")
class NotificationServiceTest {

    @Mock
    NotificationRepositoryPort notificationRepository;

    @Mock
    NotificationPublisher notificationPublisher;

    private NotificationService service;

    @BeforeEach
    void setUp() {
        service = new NotificationService(notificationRepository, notificationPublisher);
    }

    @Nested
    @DisplayName("create()")
    class Create {

        @Test
        @DisplayName("deve criar notificação com os dados fornecidos")
        void deveCriarNotificacao() {
            UUID userId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            CreateNotificationRequest request = new CreateNotificationRequest(
                userId, NotificationType.TASK_ASSIGNED,
                "Tarefa atribuída", "Você recebeu uma tarefa.", "TASK", taskId
            );

            when(notificationRepository.save(any())).thenAnswer(inv -> {
                Notification n = inv.getArgument(0);
                n.setId(UUID.randomUUID());
                n.setCreatedAt(Instant.now());
                return n;
            });

            NotificationResponse response = service.create(request);

            assertThat(response.type()).isEqualTo(NotificationType.TASK_ASSIGNED);
            assertThat(response.title()).isEqualTo("Tarefa atribuída");
            assertThat(response.read()).isFalse();
        }
    }

    @Nested
    @DisplayName("markAsRead()")
    class MarkAsRead {

        @Test
        @DisplayName("deve marcar notificação como lida")
        void deveMarcarComoLida() {
            UUID userId = UUID.randomUUID();
            UUID notificationId = UUID.randomUUID();
            Notification notification = notification(notificationId, userId);

            when(notificationRepository.findByIdAndUserId(notificationId, userId))
                .thenReturn(Optional.of(notification));
            when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            NotificationResponse response = service.markAsRead(notificationId, userId);

            assertThat(response.read()).isTrue();
            assertThat(response.readAt()).isNotNull();
        }

        @Test
        @DisplayName("deve lançar exceção quando notificação não pertence ao usuário")
        void deveLancarExcecaoNotificacaoNaoEncontrada() {
            UUID userId = UUID.randomUUID();
            UUID notificationId = UUID.randomUUID();

            when(notificationRepository.findByIdAndUserId(notificationId, userId))
                .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.markAsRead(notificationId, userId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("markAllAsRead()")
    class MarkAllAsRead {

        @Test
        @DisplayName("deve invocar repositório para marcar todas como lidas")
        void deveMarcarTodasComoLidas() {
            UUID userId = UUID.randomUUID();

            service.markAllAsRead(userId);

            verify(notificationRepository).markAllAsReadByUserId(userId);
        }
    }

    @Nested
    @DisplayName("listByUser()")
    class ListByUser {

        @Test
        @DisplayName("deve retornar lista de notificações do usuário")
        void deveListarNotificacoes() {
            UUID userId = UUID.randomUUID();
            Notification n1 = notification(UUID.randomUUID(), userId);
            Notification n2 = notification(UUID.randomUUID(), userId);

            when(notificationRepository.findAllByUserId(userId)).thenReturn(List.of(n1, n2));

            List<NotificationResponse> result = service.listByUser(userId);

            assertThat(result).hasSize(2);
        }
    }

    @Nested
    @DisplayName("countUnread()")
    class CountUnread {

        @Test
        @DisplayName("deve retornar contagem de não lidas")
        void deveContarNaoLidas() {
            UUID userId = UUID.randomUUID();
            when(notificationRepository.countUnreadByUserId(userId)).thenReturn(3L);

            UnreadCountResponse result = service.countUnread(userId);

            assertThat(result.count()).isEqualTo(3L);
        }
    }

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("deve excluir notificação do usuário")
        void deveExcluirNotificacao() {
            UUID userId = UUID.randomUUID();
            UUID notificationId = UUID.randomUUID();
            Notification notification = notification(notificationId, userId);

            when(notificationRepository.findByIdAndUserId(notificationId, userId))
                .thenReturn(Optional.of(notification));

            service.delete(notificationId, userId);

            verify(notificationRepository).deleteByIdAndUserId(notificationId, userId);
        }
    }

    private Notification notification(UUID id, UUID userId) {
        Notification n = new Notification();
        n.setId(id);
        n.setUserId(userId);
        n.setType(NotificationType.TASK_ASSIGNED);
        n.setTitle("Tarefa atribuída");
        n.setRead(false);
        n.setCreatedAt(Instant.now());
        return n;
    }
}
