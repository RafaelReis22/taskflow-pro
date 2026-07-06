package com.taskflowpro.task.application.dto.response;

import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;

import java.time.LocalDate;
import java.util.UUID;

public record CalendarTaskResponse(
    UUID id,
    String title,
    TaskStatus status,
    TaskPriority priority,
    LocalDate dueDate,
    UUID projectId,
    String projectName,
    UUID assigneeId,
    String assigneeName
) {
    public static CalendarTaskResponse from(Task task, String projectName) {
        String assigneeName = task.getAssignee() != null
            ? task.getAssignee().getFirstName() + " " + task.getAssignee().getLastName()
            : null;
        UUID assigneeId = task.getAssignee() != null ? task.getAssignee().getId() : null;

        return new CalendarTaskResponse(
            task.getId(),
            task.getTitle(),
            task.getStatus(),
            task.getPriority(),
            task.getDueDate(),
            task.getProjectId(),
            projectName,
            assigneeId,
            assigneeName
        );
    }
}
