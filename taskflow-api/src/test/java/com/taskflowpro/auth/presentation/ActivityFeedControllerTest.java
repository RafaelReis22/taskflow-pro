package com.taskflowpro.auth.presentation;

import com.taskflowpro.auth.application.service.ActivityFeedService;
import com.taskflowpro.auth.domain.entity.AuditLog;
import com.taskflowpro.auth.domain.enums.AuditAction;
import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ActivityFeedController")
class ActivityFeedControllerTest {

    @Mock
    private ActivityFeedService activityFeedService;

    @Mock
    private UserRepositoryPort userRepository;

    private ActivityFeedController controller;
    private UUID projectId;

    @BeforeEach
    void setUp() {
        controller = new ActivityFeedController(activityFeedService, userRepository);
        projectId = UUID.randomUUID();
    }

    private AuditLog logComAcao(AuditAction action, UUID userId, Map<String, Object> details) {
        return AuditLog.builder()
            .id(UUID.randomUUID())
            .userId(userId)
            .action(action)
            .outcome("SUCCESS")
            .resourceId(projectId)
            .resourceType("PROJECT")
            .details(details)
            .createdAt(Instant.now())
            .build();
    }

    @Nested
    @DisplayName("getActivity")
    class GetActivity {

        @Test
        @DisplayName("resolve o nome do ator quando o usuário existe")
        void resolveNomeDoAtorQuandoUsuarioExiste() {
            UUID userId = UUID.randomUUID();
            AuditLog log = logComAcao(AuditAction.TASK_CREATED, userId, Map.of("title", "Corrigir bug"));
            Pageable pageable = PageRequest.of(0, 20);
            when(activityFeedService.findByResourceId(any(), any()))
                .thenReturn(new PageImpl<>(List.of(log), pageable, 1));
            User autor = User.builder().id(userId).firstName("Ana").lastName("Silva").build();
            when(userRepository.findById(userId)).thenReturn(Optional.of(autor));

            ResponseEntity<ApiResponse<Page<ActivityFeedController.ActivityEntryResponse>>> response =
                controller.getActivity(projectId, 0);

            ActivityFeedController.ActivityEntryResponse entry =
                response.getBody().getData().getContent().get(0);
            assertThat(entry.actorName()).isEqualTo("Ana Silva");
            assertThat(entry.action()).isEqualTo("TASK_CREATED");
            assertThat(entry.details()).contains("Corrigir bug");
        }

        @Test
        @DisplayName("usa 'Usuário removido' quando o autor não existe mais")
        void usaUsuarioRemovidoQuandoAutorNaoExiste() {
            UUID userId = UUID.randomUUID();
            AuditLog log = logComAcao(AuditAction.TASK_DELETED, userId, Map.of("title", "Tarefa X"));
            when(activityFeedService.findByResourceId(any(), any()))
                .thenReturn(new PageImpl<>(List.of(log)));
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            ResponseEntity<ApiResponse<Page<ActivityFeedController.ActivityEntryResponse>>> response =
                controller.getActivity(projectId, 0);

            assertThat(response.getBody().getData().getContent().get(0).actorName())
                .isEqualTo("Usuário removido");
        }

        @Test
        @DisplayName("usa 'Sistema' quando a entrada não possui usuário associado")
        void usaSistemaQuandoSemUsuario() {
            AuditLog log = logComAcao(AuditAction.PROJECT_CREATED, null, Map.of("name", "Projeto X"));
            when(activityFeedService.findByResourceId(any(), any()))
                .thenReturn(new PageImpl<>(List.of(log)));

            ResponseEntity<ApiResponse<Page<ActivityFeedController.ActivityEntryResponse>>> response =
                controller.getActivity(projectId, 0);

            assertThat(response.getBody().getData().getContent().get(0).actorName()).isEqualTo("Sistema");
        }

        @Test
        @DisplayName("descreve mudança de status incluindo origem e destino")
        void descreveMudancaDeStatus() {
            AuditLog log = logComAcao(AuditAction.TASK_STATUS_CHANGED, null,
                Map.of("title", "Tarefa Y", "from", "TODO", "to", "DONE"));
            when(activityFeedService.findByResourceId(any(), any()))
                .thenReturn(new PageImpl<>(List.of(log)));

            ResponseEntity<ApiResponse<Page<ActivityFeedController.ActivityEntryResponse>>> response =
                controller.getActivity(projectId, 0);

            assertThat(response.getBody().getData().getContent().get(0).details())
                .contains("Tarefa Y").contains("TODO").contains("DONE");
        }

        @Test
        @DisplayName("usa descrição padrão para ações sem tratamento específico")
        void usaDescricaoPadraoParaAcaoDesconhecida() {
            AuditLog log = logComAcao(AuditAction.ROLE_CHANGED, null, Map.of());
            when(activityFeedService.findByResourceId(any(), any()))
                .thenReturn(new PageImpl<>(List.of(log)));

            ResponseEntity<ApiResponse<Page<ActivityFeedController.ActivityEntryResponse>>> response =
                controller.getActivity(projectId, 0);

            assertThat(response.getBody().getData().getContent().get(0).details())
                .isEqualTo("role changed");
        }

        @Test
        @DisplayName("resolve autores repetidos apenas uma vez por página")
        void resolveAutoresRepetidosUmaVez() {
            UUID userId = UUID.randomUUID();
            AuditLog log1 = logComAcao(AuditAction.COMMENT_ADDED, userId, Map.of("taskTitle", "T1"));
            AuditLog log2 = logComAcao(AuditAction.COMMENT_ADDED, userId, Map.of("taskTitle", "T2"));
            when(activityFeedService.findByResourceId(any(), any()))
                .thenReturn(new PageImpl<>(List.of(log1, log2)));
            User autor = User.builder().id(userId).firstName("Bruno").lastName("Costa").build();
            when(userRepository.findById(userId)).thenReturn(Optional.of(autor));

            ResponseEntity<ApiResponse<Page<ActivityFeedController.ActivityEntryResponse>>> response =
                controller.getActivity(projectId, 0);

            List<ActivityFeedController.ActivityEntryResponse> content = response.getBody().getData().getContent();
            assertThat(content).hasSize(2);
            assertThat(content).allMatch(entry -> entry.actorName().equals("Bruno Costa"));
            verify(userRepository, times(1)).findById(userId);
        }
    }
}
