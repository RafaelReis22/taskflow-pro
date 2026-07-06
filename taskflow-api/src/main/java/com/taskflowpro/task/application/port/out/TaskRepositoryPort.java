package com.taskflowpro.task.application.port.out;

import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskStatus;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskRepositoryPort {
    Task save(Task task);
    Optional<Task> findById(UUID id);
    List<Task> findAllByProjectId(UUID projectId);
    List<Task> findAllByProjectIdAndStatus(UUID projectId, TaskStatus status);
    List<Task> findAllByProjectIdAndAssigneeId(UUID projectId, UUID assigneeId);
    List<Task> findAllByParentTaskId(UUID parentTaskId);
    boolean existsByProjectIdAndId(UUID projectId, UUID taskId);
    void softDelete(UUID id, UUID deletedBy);
    List<Task> findAssignedToUserInOrganization(
        UUID orgId, UUID userId, List<TaskStatus> statuses, Pageable pageable);
    List<Task> findAllInOrganizationWithDueDateBetween(UUID orgId, LocalDate start, LocalDate end);
}
