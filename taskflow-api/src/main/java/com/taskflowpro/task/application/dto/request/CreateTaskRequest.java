package com.taskflowpro.task.application.dto.request;

import com.taskflowpro.task.domain.enums.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateTaskRequest(
    @NotBlank @Size(max = 500) String title,
    @Size(max = 10000) String description,
    TaskPriority priority,
    UUID assigneeId,
    UUID parentTaskId,
    LocalDate dueDate,
    BigDecimal estimatedHours
) {}
