package com.taskflowpro.task.application.port.out;

import com.taskflowpro.task.domain.entity.TaskAssignee;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskAssigneeRepositoryPort {
    TaskAssignee save(TaskAssignee assignee);
    Optional<TaskAssignee> findByTaskIdAndUserId(UUID taskId, UUID userId);
    List<TaskAssignee> findAllByTaskId(UUID taskId);
    boolean existsByTaskIdAndUserId(UUID taskId, UUID userId);
    void delete(TaskAssignee assignee);
}
