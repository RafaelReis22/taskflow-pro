package com.taskflowpro.task.application.service;

import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.user.domain.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("TaskDueDateScheduler")
class TaskDueDateSchedulerTest {

    @Mock
    private DueDateTaskRepository dueDateTaskRepository;

    @Mock
    private EmailServicePort emailService;

    private TaskDueDateScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new TaskDueDateScheduler(dueDateTaskRepository, emailService);
        ReflectionTestUtils.setField(scheduler, "frontendUrl", "https://app.taskflowpro.com");
    }

    @Nested
    @DisplayName("enviarLembretesPrazo")
    class EnviarLembretesPrazo {

        @Test
        @DisplayName("envia lembrete apenas para tarefas com responsável atribuído")
        void deveEnviarLembreteApenasParaTarefasComResponsavel() {
            LocalDate amanha = LocalDate.now().plusDays(1);
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();

            User assignee = User.builder()
                .id(UUID.randomUUID())
                .email("dest@test.com")
                .firstName("Otavio")
                .build();
            Task comResponsavel = Task.builder()
                .id(taskId).projectId(projectId).title("Entregar release")
                .assignee(assignee).dueDate(amanha).build();
            Task semResponsavel = Task.builder()
                .id(UUID.randomUUID()).projectId(projectId).title("Sem responsável")
                .dueDate(amanha).build();

            when(dueDateTaskRepository.findByDueDateAndDeletedAtIsNull(amanha))
                .thenReturn(List.of(comResponsavel, semResponsavel));

            scheduler.enviarLembretesPrazo();

            verify(emailService, times(1)).sendDueDateReminder(
                eq("dest@test.com"), eq("Otavio"), eq("Entregar release"), eq(amanha), any());
        }

        @Test
        @DisplayName("monta a URL da tarefa com projectId e taskId")
        void deveMontarUrlComProjectIdETaskId() {
            LocalDate amanha = LocalDate.now().plusDays(1);
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            User assignee = User.builder().id(UUID.randomUUID())
                .email("dest@test.com").firstName("Paula").build();
            Task task = Task.builder()
                .id(taskId).projectId(projectId).title("Tarefa X")
                .assignee(assignee).dueDate(amanha).build();

            when(dueDateTaskRepository.findByDueDateAndDeletedAtIsNull(amanha))
                .thenReturn(List.of(task));

            scheduler.enviarLembretesPrazo();

            String urlEsperada = "https://app.taskflowpro.com/dashboard/projects/" + projectId
                + "?task=" + taskId;
            verify(emailService).sendDueDateReminder(
                eq("dest@test.com"), eq("Paula"), eq("Tarefa X"), eq(amanha), eq(urlEsperada));
        }

        @Test
        @DisplayName("não envia nenhum lembrete quando não há tarefas vencendo amanhã")
        void naoDeveEnviarLembreteSemTarefas() {
            LocalDate amanha = LocalDate.now().plusDays(1);
            when(dueDateTaskRepository.findByDueDateAndDeletedAtIsNull(amanha)).thenReturn(List.of());

            scheduler.enviarLembretesPrazo();

            verify(emailService, never()).sendDueDateReminder(any(), any(), any(), any(), any());
        }
    }
}
