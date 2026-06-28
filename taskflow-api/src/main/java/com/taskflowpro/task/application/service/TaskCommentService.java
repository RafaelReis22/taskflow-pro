package com.taskflowpro.task.application.service;

import com.taskflowpro.auth.application.port.out.AuditLogPort;
import com.taskflowpro.auth.domain.enums.AuditAction;
import com.taskflowpro.notification.application.dto.request.CreateNotificationRequest;
import com.taskflowpro.notification.application.event.NotificationEvent;
import com.taskflowpro.notification.domain.enums.NotificationType;
import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.entity.ProjectMember;
import com.taskflowpro.task.application.dto.request.CreateCommentRequest;
import com.taskflowpro.task.application.dto.response.TaskCommentResponse;
import com.taskflowpro.task.application.port.out.TaskCommentRepositoryPort;
import com.taskflowpro.task.application.port.out.TaskRepositoryPort;
import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.entity.TaskComment;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskCommentService {

    private final TaskCommentRepositoryPort commentRepository;
    private final TaskRepositoryPort taskRepository;
    private final ProjectRepositoryPort projectRepository;
    private final ProjectMemberRepositoryPort projectMemberRepository;
    private final UserRepositoryPort userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditLogPort auditLog;

    @Transactional
    public TaskCommentResponse addComment(UUID orgId, UUID projectId, UUID taskId,
                                          CreateCommentRequest request, UUID authorId) {
        Project project = loadProject(projectId, orgId);
        assertProjectMember(project, authorId);
        Task task = loadTask(taskId, projectId);

        User author = userRepository.findById(authorId)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        TaskComment comment = TaskComment.builder()
            .task(task)
            .author(author)
            .content(request.content())
            .build();

        TaskCommentResponse response = TaskCommentResponse.from(commentRepository.save(comment));

        auditLog.logResourceEvent(authorId, AuditAction.COMMENT_ADDED, projectId, "PROJECT",
            Map.of("taskId", taskId.toString(), "taskTitle", task.getTitle()));

        if (!task.getReporterId().equals(authorId)) {
            eventPublisher.publishEvent(new NotificationEvent(this,
                new CreateNotificationRequest(
                    task.getReporterId(),
                    NotificationType.COMMENT_ADDED,
                    "Novo comentário na sua tarefa",
                    author.getFirstName() + " comentou em \"" + task.getTitle() + "\".",
                    "TASK",
                    task.getId()
                )));
        }

        return response;
    }

    @Transactional(readOnly = true)
    public List<TaskCommentResponse> listComments(UUID orgId, UUID projectId, UUID taskId, UUID requesterId) {
        Project project = loadProject(projectId, orgId);
        assertProjectMember(project, requesterId);
        loadTask(taskId, projectId);

        return commentRepository.findAllByTaskId(taskId).stream()
            .filter(c -> !c.isDeleted())
            .map(TaskCommentResponse::from)
            .toList();
    }

    @Transactional
    public void deleteComment(UUID orgId, UUID projectId, UUID taskId, UUID commentId, UUID requesterId) {
        loadProject(projectId, orgId);
        loadTask(taskId, projectId);

        TaskComment comment = commentRepository.findByIdAndTaskId(commentId, taskId)
            .filter(c -> !c.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Comentário não encontrado"));

        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, requesterId)
            .orElseThrow(() -> new BusinessException("Acesso negado", HttpStatus.FORBIDDEN));

        boolean isManager = member.getRole().canManageProject();
        boolean isAuthor = comment.isAuthor(requesterId);
        if (!isManager && !isAuthor) {
            throw new BusinessException(
                "Apenas o autor ou um MANAGER pode excluir este comentário", HttpStatus.FORBIDDEN);
        }

        commentRepository.softDelete(commentId);
    }

    private Project loadProject(UUID projectId, UUID orgId) {
        Project project = projectRepository.findById(projectId)
            .filter(p -> !p.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Projeto não encontrado"));
        if (!project.getOrganizationId().equals(orgId)) {
            throw new ResourceNotFoundException("Projeto não pertence a esta organização");
        }
        return project;
    }

    private Task loadTask(UUID taskId, UUID projectId) {
        return taskRepository.findById(taskId)
            .filter(t -> !t.isDeleted() && t.getProjectId().equals(projectId))
            .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada"));
    }

    private void assertProjectMember(Project project, UUID userId) {
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId);
        if (!isMember) {
            throw new BusinessException("Acesso negado ao projeto", HttpStatus.FORBIDDEN);
        }
    }
}
