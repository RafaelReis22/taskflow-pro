package com.taskflowpro.task.application.service;

import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("TaskAssignedEmailHandler")
class TaskAssignedEmailHandlerTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private EmailServicePort emailService;

    private TaskAssignedEmailHandler handler;

    @BeforeEach
    void setUp() {
        handler = new TaskAssignedEmailHandler(userRepository, emailService);
        ReflectionTestUtils.setField(handler, "frontendUrl", "https://app.taskflowpro.com");
    }

    @Nested
    @DisplayName("notifyAssignee")
    class NotifyAssignee {

        @Test
        @DisplayName("envia e-mail de tarefa atribuída quando o usuário existe")
        void deveEnviarEmailQuandoUsuarioExiste() {
            UUID taskId = UUID.randomUUID();
            UUID assigneeId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            User assignee = User.builder().id(assigneeId).email("dest@test.com").firstName("Rui").build();
            when(userRepository.findById(assigneeId)).thenReturn(Optional.of(assignee));

            handler.notifyAssignee(taskId, "Corrigir bug", assigneeId, projectId, "Projeto X");

            verify(emailService).sendTaskAssigned(
                "dest@test.com", "Rui", "Corrigir bug", "Projeto X",
                "https://app.taskflowpro.com/dashboard/projects/" + projectId + "?task=" + taskId);
        }

        @Test
        @DisplayName("não envia e-mail quando o usuário responsável não é encontrado")
        void naoDeveEnviarEmailQuandoUsuarioNaoEncontrado() {
            UUID taskId = UUID.randomUUID();
            UUID assigneeId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            when(userRepository.findById(assigneeId)).thenReturn(Optional.empty());

            handler.notifyAssignee(taskId, "Corrigir bug", assigneeId, projectId, "Projeto X");

            verify(emailService, never()).sendTaskAssigned(any(), any(), any(), any(), any());
        }
    }
}
