package com.taskflowpro.task.infrastructure.persistence;

import com.taskflowpro.task.application.port.out.TaskRepositoryPort;
import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TaskRepositoryAdapter implements TaskRepositoryPort {

    private final TaskJpaRepository jpa;

    @Override
    public Task save(Task task) {
        return jpa.save(task);
    }

    @Override
    public Optional<Task> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public List<Task> findAllByProjectId(UUID projectId) {
        return jpa.findAllByProjectId(projectId);
    }

    @Override
    public List<Task> findAllByProjectIdAndStatus(UUID projectId, TaskStatus status) {
        return jpa.findAllByProjectIdAndStatus(projectId, status);
    }

    @Override
    public List<Task> findAllByProjectIdAndAssigneeId(UUID projectId, UUID assigneeId) {
        return jpa.findAllByProjectIdAndAssigneeId(projectId, assigneeId);
    }

    @Override
    public List<Task> findAllByParentTaskId(UUID parentTaskId) {
        return jpa.findAllByParentTaskId(parentTaskId);
    }

    @Override
    public boolean existsByProjectIdAndId(UUID projectId, UUID taskId) {
        return jpa.existsByProjectIdAndId(projectId, taskId);
    }

    @Override
    public void softDelete(UUID id, UUID deletedBy) {
        jpa.softDelete(id, deletedBy, Instant.now());
    }

    @Override
    public List<Task> findAssignedToUserInOrganization(
            UUID orgId, UUID userId, List<TaskStatus> statuses, Pageable pageable) {
        return jpa.findAssignedToUserInOrganization(orgId, userId, statuses, pageable);
    }

    @Override
    public List<Task> findAllInOrganizationWithDueDateBetween(
            UUID orgId, LocalDate start, LocalDate end) {
        return jpa.findAllInOrganizationWithDueDateBetween(orgId, start, end);
    }
}
