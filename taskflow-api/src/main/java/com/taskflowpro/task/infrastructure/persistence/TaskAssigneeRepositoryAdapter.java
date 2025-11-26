package com.taskflowpro.task.infrastructure.persistence;

import com.taskflowpro.task.application.port.out.TaskAssigneeRepositoryPort;
import com.taskflowpro.task.domain.entity.TaskAssignee;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TaskAssigneeRepositoryAdapter implements TaskAssigneeRepositoryPort {

    private final TaskAssigneeJpaRepository jpa;

    @Override
    public TaskAssignee save(TaskAssignee assignee) {
        return jpa.save(assignee);
    }

    @Override
    public Optional<TaskAssignee> findByTaskIdAndUserId(UUID taskId, UUID userId) {
        return jpa.findByTaskIdAndUserId(taskId, userId);
    }

    @Override
    public List<TaskAssignee> findAllByTaskId(UUID taskId) {
        return jpa.findAllByTaskId(taskId);
    }

    @Override
    public boolean existsByTaskIdAndUserId(UUID taskId, UUID userId) {
        return jpa.existsByTaskIdAndUserId(taskId, userId);
    }

    @Override
    public void delete(TaskAssignee assignee) {
        jpa.delete(assignee);
    }
}
