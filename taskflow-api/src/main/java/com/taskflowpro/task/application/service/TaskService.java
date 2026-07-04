package com.taskflowpro.task.application.service;

import com.taskflowpro.auth.application.port.out.AuditLogPort;
import com.taskflowpro.auth.domain.enums.AuditAction;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.entity.ProjectMember;
import com.taskflowpro.project.domain.enums.ProjectMemberRole;
import com.taskflowpro.notification.application.dto.request.CreateNotificationRequest;
import com.taskflowpro.notification.application.event.NotificationEvent;
import com.taskflowpro.notification.domain.enums.NotificationType;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepositoryPort taskRepository;
    private final ProjectRepositoryPort projectRepository;
    private final ProjectMemberRepositoryPort projectMemberRepository;
    private final OrganizationMemberRepositoryPort orgMemberRepository;
    private final UserRepositoryPort userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final TaskAssignedEmailHandler taskAssignedEmailHandler;
    private final AuditLogPort auditLog;

    @Transactional
    public TaskResponse create(UUID orgId, UUID projectId, CreateTaskRequest request, UUID reporterId) {
        Project project = loadProject(projectId);
        assertProjectBelongsToOrg(project, orgId);
        assertProjectMemberCanWrite(project, reporterId);

        User assignee = null;
        if (request.assigneeId() != null) {
            assignee = userRepository.findById(request.assigneeId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário assignee não encontrado"));
            boolean assigneeIsMember = projectMemberRepository
                .existsByProjectIdAndUserId(projectId, request.assigneeId());
            if (!assigneeIsMember) {
                throw new BusinessException("Assignee não é membro do projeto", HttpStatus.UNPROCESSABLE_ENTITY);
            }
        }

        if (request.parentTaskId() != null) {
            boolean parentExists = taskRepository.existsByProjectIdAndId(projectId, request.parentTaskId());
            if (!parentExists) {
                throw new ResourceNotFoundException("Tarefa pai não encontrada neste projeto");
            }
        }

        int position = taskRepository.findAllByProjectId(projectId).size();

        Task task = Task.builder()
            .projectId(projectId)
            .parentTaskId(request.parentTaskId())
            .title(request.title())
            .description(request.description())
            .status(TaskStatus.TODO)
            .priority(request.priority() != null ? request.priority() : TaskPriority.NONE)
            .assignee(assignee)
            .reporterId(reporterId)
            .dueDate(request.dueDate())
            .estimatedHours(request.estimatedHours())
            .position(position)
            .build();

        Task saved = taskRepository.save(task);
        log.info("Tarefa criada: id={} projeto={} reporter={}", saved.getId(), projectId, reporterId);
        auditLog.logResourceEvent(reporterId, AuditAction.TASK_CREATED, projectId, "PROJECT",
            Map.of("taskId", saved.getId().toString(), "title", saved.getTitle()));

        if (assignee != null && !assignee.getId().equals(reporterId)) {
            eventPublisher.publishEvent(new NotificationEvent(this,
                new CreateNotificationRequest(
                    assignee.getId(),
                    NotificationType.TASK_ASSIGNED,
                    "Tarefa atribuída a você",
                    "\"" + saved.getTitle() + "\" foi atribuída a você.",
                    "TASK",
                    saved.getId()
                )));
            taskAssignedEmailHandler.notifyAssignee(
                saved.getId(), saved.getTitle(), assignee.getId(),
                projectId, project.getName());
        }

        return TaskResponse.from(saved);
    }

    @Transactional
    public TaskResponse update(UUID orgId, UUID projectId, UUID taskId, UpdateTaskRequest request, UUID requesterId) {
        Project project = loadProject(projectId);
        assertProjectBelongsToOrg(project, orgId);
        assertProjectMemberCanWrite(project, requesterId);

        Task task = loadTask(taskId, projectId);
        TaskStatus previousStatus = task.getStatus();

        if (request.title() != null) {
            task.setTitle(request.title());
        }
        if (request.description() != null) {
            task.setDescription(request.description());
        }
        if (request.status() != null) {
            task.setStatus(request.status());
        }
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        if (request.dueDate() != null) {
            task.setDueDate(request.dueDate());
        }
        if (request.estimatedHours() != null) {
            task.setEstimatedHours(request.estimatedHours());
        }
        if (request.actualHours() != null) {
            task.setActualHours(request.actualHours());
        }

        User newAssignee = null;
        boolean assigneeChanged = false;
        if (request.unassign()) {
            assigneeChanged = task.getAssignee() != null;
            task.setAssignee(null);
        } else if (request.assigneeId() != null) {
            boolean alreadyAssignee = task.getAssignee() != null
                && task.getAssignee().getId().equals(request.assigneeId());
            if (!alreadyAssignee) {
                newAssignee = userRepository.findById(request.assigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Usuário assignee não encontrado"));
                boolean assigneeIsMember = projectMemberRepository
                    .existsByProjectIdAndUserId(projectId, request.assigneeId());
                if (!assigneeIsMember) {
                    throw new BusinessException("Assignee não é membro do projeto", HttpStatus.UNPROCESSABLE_ENTITY);
                }
                task.setAssignee(newAssignee);
                assigneeChanged = true;
            }
        }

        Task saved = taskRepository.save(task);

        if (assigneeChanged && newAssignee != null && !newAssignee.getId().equals(requesterId)) {
            eventPublisher.publishEvent(new NotificationEvent(this,
                new CreateNotificationRequest(
                    newAssignee.getId(),
                    NotificationType.TASK_ASSIGNED,
                    "Tarefa atribuída a você",
                    "\"" + saved.getTitle() + "\" foi atribuída a você.",
                    "TASK",
                    saved.getId()
                )));
            taskAssignedEmailHandler.notifyAssignee(
                saved.getId(), saved.getTitle(), newAssignee.getId(),
                projectId, project.getName());
        }

        if (request.status() != null && request.status() != previousStatus) {
            auditLog.logResourceEvent(requesterId, AuditAction.TASK_STATUS_CHANGED, projectId, "PROJECT",
                Map.of("taskId", taskId.toString(), "title", saved.getTitle(),
                    "from", previousStatus.name(), "to", saved.getStatus().name()));
        }

        return TaskResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public TaskResponse findById(UUID orgId, UUID projectId, UUID taskId, UUID requesterId) {
        Project project = loadProject(projectId);
        assertProjectBelongsToOrg(project, orgId);
        assertProjectMemberExists(project, requesterId);
        return TaskResponse.from(loadTask(taskId, projectId));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listByProject(UUID orgId, UUID projectId, UUID requesterId) {
        Project project = loadProject(projectId);
        assertProjectBelongsToOrg(project, orgId);
        assertProjectMemberExists(project, requesterId);
        return taskRepository.findAllByProjectId(projectId).stream()
            .filter(t -> !t.isDeleted())
            .map(TaskResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listMyTasks(
            UUID orgId, UUID userId, List<TaskStatus> statuses, int limit) {
        boolean isMember = orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId);
        if (!isMember) {
            throw new BusinessException("Acesso negado à organização", HttpStatus.FORBIDDEN);
        }
        return taskRepository
            .findAssignedToUserInOrganization(orgId, userId, statuses, PageRequest.of(0, limit))
            .stream()
            .map(TaskResponse::from)
            .toList();
    }

    @Transactional
    public void delete(UUID orgId, UUID projectId, UUID taskId, UUID requesterId) {
        Project project = loadProject(projectId);
        assertProjectBelongsToOrg(project, orgId);
        Task task = loadTask(taskId, projectId);

        ProjectMember member = projectMemberRepository
            .findByProjectIdAndUserId(projectId, requesterId)
            .orElseThrow(() -> new BusinessException("Acesso negado", HttpStatus.FORBIDDEN));

        boolean isManager = member.getRole() == ProjectMemberRole.MANAGER;
        boolean isReporter = task.isReportedBy(requesterId);
        if (!isManager && !isReporter) {
            throw new BusinessException(
                "Apenas o criador ou um MANAGER pode excluir esta tarefa", HttpStatus.FORBIDDEN);
        }

        taskRepository.softDelete(taskId, requesterId);
        log.info("Tarefa excluída: id={} por={}", taskId, requesterId);
        auditLog.logResourceEvent(requesterId, AuditAction.TASK_DELETED, projectId, "PROJECT",
            Map.of("taskId", taskId.toString(), "title", task.getTitle()));
    }

    private Project loadProject(UUID projectId) {
        return projectRepository.findById(projectId)
            .filter(p -> !p.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Projeto não encontrado"));
    }

    private Task loadTask(UUID taskId, UUID projectId) {
        return taskRepository.findById(taskId)
            .filter(t -> !t.isDeleted() && t.getProjectId().equals(projectId))
            .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada"));
    }

    private void assertProjectBelongsToOrg(Project project, UUID orgId) {
        if (!project.getOrganizationId().equals(orgId)) {
            throw new ResourceNotFoundException("Projeto não pertence a esta organização");
        }
    }

    private ProjectMember assertProjectMemberCanWrite(Project project, UUID userId) {
        return projectMemberRepository.findByProjectIdAndUserId(project.getId(), userId)
            .filter(m -> m.getRole().canWriteTasks())
            .orElseThrow(() -> new BusinessException(
                "Permissão insuficiente para criar ou editar tarefas", HttpStatus.FORBIDDEN));
    }

    private void assertProjectMemberExists(Project project, UUID userId) {
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId);
        if (!isMember) {
            throw new BusinessException("Acesso negado ao projeto", HttpStatus.FORBIDDEN);
        }
    }
}
