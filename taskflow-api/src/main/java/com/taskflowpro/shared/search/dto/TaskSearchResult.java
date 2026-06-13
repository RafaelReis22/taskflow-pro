package com.taskflowpro.shared.search.dto;

import com.taskflowpro.task.domain.entity.Task;

import java.time.LocalDate;
import java.util.UUID;

public record TaskSearchResult(
    UUID id,
    String title,
    String status,
    String priority,
    UUID projectId,
    LocalDate dueDate
) {
    public static TaskSearchResult from(Task t) {
        return new TaskSearchResult(
            t.getId(), t.getTitle(),
            t.getStatus().name(), t.getPriority().name(),
            t.getProjectId(), t.getDueDate()
        );
    }
}
