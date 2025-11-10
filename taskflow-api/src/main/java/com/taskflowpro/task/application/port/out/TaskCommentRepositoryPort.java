package com.taskflowpro.task.application.port.out;

import com.taskflowpro.task.domain.entity.TaskComment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskCommentRepositoryPort {
    TaskComment save(TaskComment comment);
    Optional<TaskComment> findByIdAndTaskId(UUID id, UUID taskId);
    List<TaskComment> findAllByTaskId(UUID taskId);
    void softDelete(UUID id);
}
