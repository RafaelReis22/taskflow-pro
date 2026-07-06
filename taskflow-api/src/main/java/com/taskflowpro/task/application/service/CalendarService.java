package com.taskflowpro.task.application.service;

import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.task.application.dto.response.CalendarTaskResponse;
import com.taskflowpro.task.application.port.out.TaskRepositoryPort;
import com.taskflowpro.task.domain.entity.Task;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

// Alimenta a visão de Calendário/Timeline — prazos de tarefas de todos
// os projetos da organização num só lugar, complemento do board Kanban
// (visão por status) com uma visão por tempo.
@Service
@RequiredArgsConstructor
public class CalendarService {

    private final TaskRepositoryPort taskRepository;
    private final ProjectRepositoryPort projectRepository;
    private final ProjectMemberRepositoryPort projectMemberRepository;
    private final OrganizationMemberRepositoryPort orgMemberRepository;

    @Transactional(readOnly = true)
    public List<CalendarTaskResponse> listTasksInRange(
            UUID orgId, UUID userId, LocalDate start, LocalDate end) {
        if (!orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)) {
            throw new BusinessException(
                "Acesso negado: você não é membro desta organização", HttpStatus.FORBIDDEN);
        }
        if (end.isBefore(start)) {
            throw new BusinessException(
                "Data final não pode ser anterior à data inicial", HttpStatus.BAD_REQUEST);
        }

        List<Project> projects = projectRepository.findAllByOrganizationId(orgId);
        Map<UUID, Project> projectById = projects.stream()
            .collect(Collectors.toMap(Project::getId, Function.identity()));

        List<Task> tasks = taskRepository.findAllInOrganizationWithDueDateBetween(orgId, start, end);

        return tasks.stream()
            .filter(task -> isVisible(projectById.get(task.getProjectId()), userId))
            .map(task -> CalendarTaskResponse.from(task, projectById.get(task.getProjectId()).getName()))
            .toList();
    }

    private boolean isVisible(Project project, UUID userId) {
        if (project == null) {
            return false;
        }
        if (project.getVisibility() == ProjectVisibility.PRIVATE) {
            return projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId);
        }
        return true;
    }
}
