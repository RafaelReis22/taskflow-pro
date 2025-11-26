package com.taskflowpro.task.application.dto.response;

import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TaskResponse(
    UUID id,
    UUID projectId,
    UUID parentTaskId,
    String title,
    String description,
    TaskStatus status,
    TaskPriority priority,
    UUID assigneeId,
    String assigneeName,
    UUID reporterId,
    LocalDate dueDate,
    BigDecimal estimatedHours,
    BigDecimal actualHours,
    Integer position,
    Instant createdAt,
    Instant updatedAt
) {
    public static TaskResponse from(Task task) {
        String assigneeName = task.getAssignee() != null
            ? task.getAssignee().getFirstName() + " " + task.getAssignee().getLastName()
            : null;
        UUID assigneeId = task.getAssignee() != null ? task.getAssignee().getId() : null;

        return new TaskResponse(
            task.getId(),
            task.getProjectId(),
            task.getParentTaskId(),
            task.getTitle(),
            task.getDescription(),
            task.getStatus(),
            task.getPriority(),
            assigneeId,
            assigneeName,
            task.getReporterId(),
            task.getDueDate(),
            task.getEstimatedHours(),
            task.getActualHours(),
            task.getPosition(),
            task.getCreatedAt(),
            task.getUpdatedAt()
        );
    }
}
