package com.taskflowpro.task.application.service;

import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.entity.ProjectMember;
import com.taskflowpro.project.domain.enums.ProjectMemberRole;
import com.taskflowpro.project.domain.enums.ProjectStatus;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
import com.taskflowpro.task.application.dto.request.CreateCommentRequest;
import com.taskflowpro.task.application.dto.response.TaskCommentResponse;
import com.taskflowpro.task.application.port.out.TaskCommentRepositoryPort;
import com.taskflowpro.task.application.port.out.TaskRepositoryPort;
import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.entity.TaskComment;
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
@DisplayName("TaskCommentService")
class TaskCommentServiceTest {

    @Mock TaskCommentRepositoryPort commentRepository;
    @Mock TaskRepositoryPort taskRepository;
    @Mock ProjectRepositoryPort projectRepository;
    @Mock ProjectMemberRepositoryPort projectMemberRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock com.taskflowpro.auth.application.port.out.AuditLogPort auditLog;

    private TaskCommentService service;

    @BeforeEach
    void setUp() {
        service = new TaskCommentService(
            commentRepository, taskRepository, projectRepository,
            projectMemberRepository, userRepository, eventPublisher, auditLog);
    }

    @Nested
    @DisplayName("addComment()")
    class AddComment {

        @Test
        @DisplayName("deve adicionar comentário quando usuário é membro do projeto")
        void deveAdicionarComentario() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID authorId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            Task task = task(taskId, projectId);
            User author = user(authorId);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(projectMemberRepository.existsByProjectIdAndUserId(projectId, authorId)).thenReturn(true);
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(userRepository.findById(authorId)).thenReturn(Optional.of(author));
            when(commentRepository.save(any())).thenAnswer(inv -> {
                TaskComment c = inv.getArgument(0);
                c.setId(UUID.randomUUID());
                return c;
            });

            CreateCommentRequest request = new CreateCommentRequest("Ótima tarefa!");
            TaskCommentResponse response = service.addComment(orgId, projectId, taskId, request, authorId);

            assertThat(response.content()).isEqualTo("Ótima tarefa!");
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário não é membro do projeto")
        void deveLancarExcecaoNaoMembro() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID outroId = UUID.randomUUID();
            Project project = project(orgId, projectId);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(projectMemberRepository.existsByProjectIdAndUserId(projectId, outroId)).thenReturn(false);

            assertThatThrownBy(() -> service.addComment(orgId, projectId, taskId, new CreateCommentRequest("msg"), outroId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Acesso negado");
        }
    }

    @Nested
    @DisplayName("deleteComment()")
    class DeleteComment {

        @Test
        @DisplayName("deve excluir comentário quando requisitante é o autor")
        void deveExcluirComentarioQuandoAutor() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID commentId = UUID.randomUUID();
            UUID authorId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            Task task = task(taskId, projectId);
            User author = user(authorId);
            TaskComment comment = comment(commentId, task, author);
            ProjectMember member = memberOf(projectId, authorId, ProjectMemberRole.MEMBER);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(commentRepository.findByIdAndTaskId(commentId, taskId)).thenReturn(Optional.of(comment));
            when(projectMemberRepository.findByProjectIdAndUserId(projectId, authorId))
                .thenReturn(Optional.of(member));

            service.deleteComment(orgId, projectId, taskId, commentId, authorId);

            verify(commentRepository).softDelete(commentId);
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário não é autor nem MANAGER")
        void deveLancarExcecaoSemPermissao() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID commentId = UUID.randomUUID();
            UUID authorId = UUID.randomUUID();
            UUID outroId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            Task task = task(taskId, projectId);
            User author = user(authorId);
            TaskComment comment = comment(commentId, task, author);
            ProjectMember outro = memberOf(projectId, outroId, ProjectMemberRole.VIEWER);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(commentRepository.findByIdAndTaskId(commentId, taskId)).thenReturn(Optional.of(comment));
            when(projectMemberRepository.findByProjectIdAndUserId(projectId, outroId))
                .thenReturn(Optional.of(outro));

            assertThatThrownBy(() -> service.deleteComment(orgId, projectId, taskId, commentId, outroId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("autor ou um MANAGER");
        }
    }

    @Nested
    @DisplayName("listComments()")
    class ListComments {

        @Test
        @DisplayName("deve listar comentários não deletados da tarefa")
        void deveListarComentarios() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID taskId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Project project = project(orgId, projectId);
            Task task = task(taskId, projectId);
            User author = user(userId);
            TaskComment comment = comment(UUID.randomUUID(), task, author);

            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(projectMemberRepository.existsByProjectIdAndUserId(projectId, userId)).thenReturn(true);
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(commentRepository.findAllByTaskId(taskId)).thenReturn(List.of(comment));

            List<TaskCommentResponse> result = service.listComments(orgId, projectId, taskId, userId);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).content()).isEqualTo("Comentário teste");
        }
    }

    private Project project(UUID orgId, UUID projectId) {
        return Project.builder()
            .id(projectId).organizationId(orgId)
            .ownerId(UUID.randomUUID()).name("Projeto").slug("projeto")
            .status(ProjectStatus.ACTIVE).visibility(ProjectVisibility.ORGANIZATION)
            .createdAt(Instant.now()).updatedAt(Instant.now()).build();
    }

    private Task task(UUID taskId, UUID projectId) {
        Task t = new Task();
        t.setId(taskId);
        t.setProjectId(projectId);
        t.setReporterId(UUID.randomUUID());
        t.setTitle("Tarefa");
        t.setStatus(TaskStatus.TODO);
        t.setPriority(TaskPriority.NONE);
        t.setPosition(0);
        t.setCreatedAt(Instant.now());
        t.setUpdatedAt(Instant.now());
        return t;
    }

    private TaskComment comment(UUID commentId, Task task, User author) {
        TaskComment c = new TaskComment();
        c.setId(commentId);
        c.setTask(task);
        c.setAuthor(author);
        c.setContent("Comentário teste");
        c.setCreatedAt(Instant.now());
        c.setUpdatedAt(Instant.now());
        return c;
    }

    private ProjectMember memberOf(UUID projectId, UUID userId, ProjectMemberRole role) {
        return ProjectMember.builder()
            .id(UUID.randomUUID()).user(user(userId)).role(role).joinedAt(Instant.now()).build();
    }

    private User user(UUID id) {
        return User.builder()
            .id(id).firstName("João").lastName("Silva")
            .email("user@example.com").emailNormalized("user@example.com")
            .passwordHash("hash").status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now()).build();
    }
}
