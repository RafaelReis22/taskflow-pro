package com.taskflowpro.task.application.service;

import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.enums.ProjectStatus;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.task.application.dto.response.CalendarTaskResponse;
import com.taskflowpro.task.application.port.out.TaskRepositoryPort;
import com.taskflowpro.task.domain.entity.Task;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CalendarService")
class CalendarServiceTest {

    @Mock TaskRepositoryPort taskRepository;
    @Mock ProjectRepositoryPort projectRepository;
    @Mock ProjectMemberRepositoryPort projectMemberRepository;
    @Mock OrganizationMemberRepositoryPort orgMemberRepository;

    private CalendarService service;

    @Nested
    @DisplayName("listTasksInRange()")
    class ListTasksInRange {

        @Test
        @DisplayName("lança exceção quando o requisitante não é membro da organização")
        void lancaExcecaoQuandoNaoEhMembro() {
            service = new CalendarService(
                taskRepository, projectRepository, projectMemberRepository, orgMemberRepository);
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(false);

            assertThatThrownBy(() -> service.listTasksInRange(
                orgId, userId, LocalDate.now(), LocalDate.now().plusDays(7)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("não é membro");
        }

        @Test
        @DisplayName("lança exceção quando data final é anterior à inicial")
        void lancaExcecaoQuandoIntervaloInvalido() {
            service = new CalendarService(
                taskRepository, projectRepository, projectMemberRepository, orgMemberRepository);
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);

            assertThatThrownBy(() -> service.listTasksInRange(
                orgId, userId, LocalDate.now(), LocalDate.now().minusDays(1)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Data final");
        }

        @Test
        @DisplayName("inclui tarefas de projetos ORGANIZATION e de projetos PRIVATE dos quais o usuário é membro")
        void incluiTarefasVisiveis() {
            service = new CalendarService(
                taskRepository, projectRepository, projectMemberRepository, orgMemberRepository);
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            LocalDate start = LocalDate.now();
            LocalDate end = start.plusDays(7);

            Project projetoAberto = project(orgId, ProjectVisibility.ORGANIZATION, "Aberto");
            Project projetoPrivadoComAcesso = project(orgId, ProjectVisibility.PRIVATE, "Privado A");
            Project projetoPrivadoSemAcesso = project(orgId, ProjectVisibility.PRIVATE, "Privado B");

            Task tarefaAberta = task(projetoAberto.getId(), start.plusDays(1));
            Task tarefaPrivadaComAcesso = task(projetoPrivadoComAcesso.getId(), start.plusDays(2));
            Task tarefaPrivadaSemAcesso = task(projetoPrivadoSemAcesso.getId(), start.plusDays(3));

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(projectRepository.findAllByOrganizationId(orgId)).thenReturn(
                List.of(projetoAberto, projetoPrivadoComAcesso, projetoPrivadoSemAcesso));
            when(taskRepository.findAllInOrganizationWithDueDateBetween(orgId, start, end)).thenReturn(
                List.of(tarefaAberta, tarefaPrivadaComAcesso, tarefaPrivadaSemAcesso));
            when(projectMemberRepository.existsByProjectIdAndUserId(projetoPrivadoComAcesso.getId(), userId))
                .thenReturn(true);
            when(projectMemberRepository.existsByProjectIdAndUserId(projetoPrivadoSemAcesso.getId(), userId))
                .thenReturn(false);

            List<CalendarTaskResponse> result = service.listTasksInRange(orgId, userId, start, end);

            assertThat(result).extracting(CalendarTaskResponse::id)
                .containsExactlyInAnyOrder(tarefaAberta.getId(), tarefaPrivadaComAcesso.getId());
        }
    }

    private Project project(UUID orgId, ProjectVisibility visibility, String name) {
        return Project.builder()
            .id(UUID.randomUUID())
            .organizationId(orgId)
            .ownerId(UUID.randomUUID())
            .name(name)
            .slug(name.toLowerCase().replace(" ", "-"))
            .status(ProjectStatus.ACTIVE)
            .visibility(visibility)
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
    }

    private Task task(UUID projectId, LocalDate dueDate) {
        return Task.builder()
            .id(UUID.randomUUID())
            .projectId(projectId)
            .title("Tarefa")
            .dueDate(dueDate)
            .build();
    }
}
