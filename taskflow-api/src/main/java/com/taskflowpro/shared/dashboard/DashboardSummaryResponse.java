package com.taskflowpro.shared.dashboard;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DashboardSummaryResponse(
    long openTasksToday,
    long overdueTasks,
    long activeProjects,
    long teamMembers,
    List<TaskSummary> myTasksToday,
    List<ActivityItem> recentActivity
) {
    public DashboardSummaryResponse {
        myTasksToday = List.copyOf(myTasksToday);
        recentActivity = List.copyOf(recentActivity);
    }

    public record TaskSummary(
        UUID id,
        String title,
        String status,
        String priority,
        String dueDate,
        String projectName
    ) {}

    public record ActivityItem(
        UUID id,
        String action,
        String entityType,
        String description,
        Instant createdAt
    ) {}
}
