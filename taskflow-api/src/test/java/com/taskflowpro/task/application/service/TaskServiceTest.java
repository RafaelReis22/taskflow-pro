package com.taskflowpro.task.application.service;

import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.entity.ProjectMember;
import com.taskflowpro.project.domain.enums.ProjectMemberRole;
import com.taskflowpro.project.domain.enums.ProjectStatus;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
import com.taskflowpro.task.application.dto.request.CreateTaskRequest;
import com.taskflowpro.task.application.dto.request.UpdateTaskRequest;
import com.taskflowpro.task.application.dto.response.TaskResponse;
import com.taskflowpro.task.application.port.out.TaskRepositoryPort;
import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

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
@DisplayName("TaskService")
class TaskServiceTest {

    @Mock TaskRepositoryPort taskRepository;
    @Mock ProjectRepositoryPort projectRepository;
    @Mock ProjectMemberRepositoryPort projectMemberRepository;
    @Mock OrganizationMemberRepositoryPort orgMemberRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock TaskAssignedEmailHandler taskAssignedEmailHandler;
    @Mock com.taskflowpro.auth.application.port.out.AuditLogPort auditLog;

    private TaskService service;

    @BeforeEach
    void setUp() {
        service = new TaskService(
            taskRepository, projectRepository, projectMemberRepository, orgMemberRepository,
            userRepository, eventPublisher, taskAssignedEmailHandler, auditLog);
    }

    @Nested
    @DisplayName("create()")
    class Create {

        @Test
        @DisplayName("deve criar tarefa com sucesso para membro com permissão de escrita")
        void deveCriarTarefaComSucesso() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID reporterId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            ProjectMember member = memberOf(projectId, reporterId, ProjectMemberRole.MEMBER);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(projectId, reporterId))
                .thenReturn(Optional.of(member));
            when(taskRepository.findAllByProjectId(projectId)).thenReturn(List.of());
            when(taskRepository.save(any())).thenAnswer(inv -> {
                Task t = inv.getArgument(0);
                t.setId(UUID.randomUUID());
                return t;
            });

            CreateTaskRequest request = new CreateTaskRequest("Minha Tarefa", null, TaskPriority.HIGH, null, null, null, null);
            TaskResponse response = service.create(orgId, projectId, request, reporterId);

            assertThat(response.title()).isEqualTo("Minha Tarefa");
            assertThat(response.status()).isEqualTo(TaskStatus.TODO);
            assertThat(response.priority()).isEqualTo(TaskPriority.HIGH);
        }

        @Test
        @DisplayName("deve lançar exceção quando requisitante é VIEWER")
        void deveLancarExcecaoParaViewer() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID viewerId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            ProjectMember viewer = memberOf(projectId, viewerId, ProjectMemberRole.VIEWER);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(projectId, viewerId))
                .thenReturn(Optional.of(viewer));

            CreateTaskRequest request = new CreateTaskRequest("Tarefa", null, null, null, null, null, null);

            assertThatThrownBy(() -> service.create(orgId, projectId, request, viewerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Permissão insuficiente");
        }

        @Test
        @DisplayName("deve lançar exceção quando assignee não é membro do projeto")
        void deveLancarExcecaoAssigneeNaoMembro() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID reporterId = UUID.randomUUID();
            UUID outsideUserId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            ProjectMember manager = memberOf(projectId, reporterId, ProjectMemberRole.MANAGER);
            User outsideUser = user(outsideUserId);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(projectId, reporterId))
                .thenReturn(Optional.of(manager));
            when(userRepository.findById(outsideUserId)).thenReturn(Optional.of(outsideUser));
            when(projectMemberRepository.existsByProjectIdAndUserId(projectId, outsideUserId))
                .thenReturn(false);

            CreateTaskRequest request = new CreateTaskRequest("Tarefa", null, null, outsideUserId, null, null, null);

            assertThatThrownBy(() -> service.create(orgId, projectId, request, reporterId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Assignee não é membro");
        }
    }

    @Nested
    @DisplayName("update()")
    class Update {

        @Test
        @DisplayName("deve atualizar status e prioridade da tarefa")
        void deveAtualizarTarefa() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            ProjectMember manager = memberOf(projectId, managerId, ProjectMemberRole.MANAGER);
            Task task = task(taskId, projectId, managerId);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(projectId, managerId))
                .thenReturn(Optional.of(manager));
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(taskRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateTaskRequest request = new UpdateTaskRequest(null, null, TaskStatus.IN_PROGRESS, TaskPriority.URGENT, null, null, null, null, false);
            TaskResponse response = service.update(orgId, projectId, taskId, request, managerId);

            assertThat(response.status()).isEqualTo(TaskStatus.IN_PROGRESS);
            assertThat(response.priority()).isEqualTo(TaskPriority.URGENT);
        }

        @Test
        @DisplayName("deve atribuir a tarefa a um membro do projeto")
        void deveAtribuirTarefaAMembro() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID assigneeId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            ProjectMember manager = memberOf(projectId, managerId, ProjectMemberRole.MANAGER);
            Task task = task(taskId, projectId, managerId);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(projectId, managerId))
                .thenReturn(Optional.of(manager));
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(userRepository.findById(assigneeId)).thenReturn(Optional.of(user(assigneeId)));
            when(projectMemberRepository.existsByProjectIdAndUserId(projectId, assigneeId)).thenReturn(true);
            when(taskRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateTaskRequest request = new UpdateTaskRequest(null, null, null, null, null, null, null, assigneeId, false);
            TaskResponse response = service.update(orgId, projectId, taskId, request, managerId);

            assertThat(response.assigneeId()).isEqualTo(assigneeId);
        }

        @Test
        @DisplayName("deve lançar exceção ao atribuir a um usuário que não é membro do projeto")
        void deveLancarExcecaoAoAtribuirNaoMembro() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID naoMembroId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            ProjectMember manager = memberOf(projectId, managerId, ProjectMemberRole.MANAGER);
            Task task = task(taskId, projectId, managerId);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(projectId, managerId))
                .thenReturn(Optional.of(manager));
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(userRepository.findById(naoMembroId)).thenReturn(Optional.of(user(naoMembroId)));
            when(projectMemberRepository.existsByProjectIdAndUserId(projectId, naoMembroId)).thenReturn(false);

            UpdateTaskRequest request = new UpdateTaskRequest(null, null, null, null, null, null, null, naoMembroId, false);

            assertThatThrownBy(() -> service.update(orgId, projectId, taskId, request, managerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("não é membro do projeto");
        }

        @Test
        @DisplayName("deve remover o responsável quando unassign=true")
        void deveRemoverResponsavel() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            ProjectMember manager = memberOf(projectId, managerId, ProjectMemberRole.MANAGER);
            Task task = task(taskId, projectId, managerId);
            task.setAssignee(user(UUID.randomUUID()));

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(projectId, managerId))
                .thenReturn(Optional.of(manager));
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(taskRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateTaskRequest request = new UpdateTaskRequest(null, null, null, null, null, null, null, null, true);
            TaskResponse response = service.update(orgId, projectId, taskId, request, managerId);

            assertThat(response.assigneeId()).isNull();
        }
    }

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("deve excluir tarefa quando requisitante é o reporter")
        void deveExcluirTarefaQuandoReporter() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID reporterId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            Task task = task(taskId, projectId, reporterId);
            ProjectMember member = memberOf(projectId, reporterId, ProjectMemberRole.MEMBER);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(projectMemberRepository.findByProjectIdAndUserId(projectId, reporterId))
                .thenReturn(Optional.of(member));

            service.delete(orgId, projectId, taskId, reporterId);

            verify(taskRepository).softDelete(taskId, reporterId);
        }

        @Test
        @DisplayName("deve lançar exceção quando não é reporter nem MANAGER")
        void deveLancarExcecaoSemPermissao() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID outroId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            Task task = task(taskId, projectId, UUID.randomUUID());
            ProjectMember viewer = memberOf(projectId, outroId, ProjectMemberRole.VIEWER);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(projectMemberRepository.findByProjectIdAndUserId(projectId, outroId))
                .thenReturn(Optional.of(viewer));

            assertThatThrownBy(() -> service.delete(orgId, projectId, taskId, outroId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("criador ou um MANAGER");
        }

        @Test
        @DisplayName("deve lançar exceção quando tarefa não existe no projeto")
        void deveLancarExcecaoTarefaNaoEncontrada() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Project project = project(orgId, projectId);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(orgId, projectId, taskId, userId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    private Project project(UUID orgId, UUID projectId) {
        return Project.builder()
            .id(projectId)
            .organizationId(orgId)
            .ownerId(UUID.randomUUID())
            .name("Projeto Teste")
            .slug("projeto-teste")
            .status(ProjectStatus.ACTIVE)
            .visibility(ProjectVisibility.ORGANIZATION)
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
    }

    private Task task(UUID taskId, UUID projectId, UUID reporterId) {
        Task t = new Task();
        t.setId(taskId);
        t.setProjectId(projectId);
        t.setReporterId(reporterId);
        t.setTitle("Tarefa Teste");
        t.setStatus(TaskStatus.TODO);
        t.setPriority(TaskPriority.NONE);
        t.setPosition(0);
        t.setCreatedAt(Instant.now());
        t.setUpdatedAt(Instant.now());
        return t;
    }

    private ProjectMember memberOf(UUID projectId, UUID userId, ProjectMemberRole role) {
        return ProjectMember.builder()
            .id(UUID.randomUUID())
            .user(user(userId))
            .role(role)
            .joinedAt(Instant.now())
            .build();
    }

    private User user(UUID id) {
        return User.builder()
            .id(id).firstName("João").lastName("Silva")
            .email("user@example.com").emailNormalized("user@example.com")
            .passwordHash("hash").status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now()).build();
    }
}
