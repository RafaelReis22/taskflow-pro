package com.taskflowpro.task.application.dto.request;

import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record UpdateTaskRequest(
    @Size(max = 500) String title,
    @Size(max = 10000) String description,
    TaskStatus status,
    TaskPriority priority,
    LocalDate dueDate,
    BigDecimal estimatedHours,
    BigDecimal actualHours,
    UUID assigneeId,
    boolean unassign
) {}
