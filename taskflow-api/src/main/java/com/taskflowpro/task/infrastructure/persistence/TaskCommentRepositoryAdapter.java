package com.taskflowpro.task.infrastructure.persistence;

import com.taskflowpro.task.application.port.out.TaskCommentRepositoryPort;
import com.taskflowpro.task.domain.entity.TaskComment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TaskCommentRepositoryAdapter implements TaskCommentRepositoryPort {

    private final TaskCommentJpaRepository jpa;

    @Override
    public TaskComment save(TaskComment comment) {
        return jpa.save(comment);
    }

    @Override
    public Optional<TaskComment> findByIdAndTaskId(UUID id, UUID taskId) {
        return jpa.findByIdAndTaskId(id, taskId);
    }

    @Override
    public List<TaskComment> findAllByTaskId(UUID taskId) {
        return jpa.findAllByTaskId(taskId);
    }

    @Override
    public void softDelete(UUID id) {
        jpa.softDelete(id, Instant.now());
    }
}
