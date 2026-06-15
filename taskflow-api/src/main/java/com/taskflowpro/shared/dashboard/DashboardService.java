package com.taskflowpro.shared.dashboard;

import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.shared.dashboard.DashboardSummaryResponse.ActivityItem;
import com.taskflowpro.shared.dashboard.DashboardSummaryResponse.TaskSummary;
import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskStatus;
import com.taskflowpro.task.infrastructure.persistence.TaskJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int ACTIVITY_LIMIT = 10;

    private final OrganizationMemberRepositoryPort orgMemberRepository;
    private final TaskJpaRepository taskRepository;
    private final JdbcTemplate jdbcTemplate;

    @Transactional(readOnly = true)
    public DashboardSummaryResponse buildSummary(UUID userId) {
        List<OrganizationMember> memberships = orgMemberRepository.findAllByUserId(userId);

        List<UUID> orgIds = memberships.stream()
            .map(m -> m.getOrganization().getId())
            .collect(Collectors.toList());

        if (orgIds.isEmpty()) {
            return new DashboardSummaryResponse(0, 0, 0, 0, List.of(), List.of());
        }

        UUID primaryOrgId = orgIds.get(0);

        long activeProjects = countActiveProjects(primaryOrgId);
        long teamMembers = orgMemberRepository.countByOrganizationId(primaryOrgId);

        List<UUID> projectIds = findProjectIds(primaryOrgId);

        List<Task> assignedTasks = projectIds.stream()
            .flatMap(pid -> taskRepository.findAllByProjectIdAndAssigneeId(pid, userId).stream())
            .collect(Collectors.toList());

        LocalDate today = LocalDate.now();
        long openTasksToday = assignedTasks.stream()
            .filter(t -> t.getDueDate() != null && t.getDueDate().equals(today))
            .filter(t -> t.getStatus() != TaskStatus.DONE)
            .count();

        long overdueTasks = assignedTasks.stream()
            .filter(t -> t.getDueDate() != null && t.getDueDate().isBefore(today))
            .filter(t -> t.getStatus() != TaskStatus.DONE)
            .count();

        List<TaskSummary> myTasksToday = assignedTasks.stream()
            .filter(t -> t.getDueDate() != null && t.getDueDate().equals(today))
            .filter(t -> t.getStatus() != TaskStatus.DONE)
            .limit(5)
            .map(t -> new TaskSummary(
                t.getId(),
                t.getTitle(),
                t.getStatus().name(),
                t.getPriority().name(),
                today.toString(),
                "Projeto"
            ))
            .collect(Collectors.toList());

        List<ActivityItem> recentActivity = findRecentActivity(userId);

        return new DashboardSummaryResponse(
            openTasksToday,
            overdueTasks,
            activeProjects,
            teamMembers,
            myTasksToday,
            recentActivity
        );
    }

    private long countActiveProjects(UUID orgId) {
        try {
            Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM projects WHERE organization_id = ? AND deleted_at IS NULL",
                Long.class, orgId);
            return count != null ? count : 0L;
        } catch (Exception e) {
            log.warn("Erro ao contar projetos ativos: {}", e.getMessage());
            return 0L;
        }
    }

    private List<UUID> findProjectIds(UUID orgId) {
        try {
            return jdbcTemplate.queryForList(
                "SELECT id FROM projects WHERE organization_id = ? AND deleted_at IS NULL LIMIT 50",
                UUID.class, orgId);
        } catch (Exception e) {
            log.warn("Erro ao buscar projetos: {}", e.getMessage());
            return List.of();
        }
    }

    private List<ActivityItem> findRecentActivity(UUID userId) {
        try {
            return jdbcTemplate.query(
                "SELECT id, action, resource_type, description, created_at FROM audit_logs "
                + "WHERE user_id = ? ORDER BY created_at DESC LIMIT ?",
                (rs, rowNum) -> new ActivityItem(
                    UUID.fromString(rs.getString("id")),
                    rs.getString("action"),
                    rs.getString("resource_type"),
                    rs.getString("description"),
                    rs.getTimestamp("created_at").toInstant()
                ),
                userId, ACTIVITY_LIMIT
            );
        } catch (Exception e) {
            log.warn("Erro ao buscar atividade recente: {}", e.getMessage());
            return List.of();
        }
    }
}
