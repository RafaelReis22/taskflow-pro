package com.taskflowpro.task.infrastructure.persistence;

import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TaskJpaRepository extends JpaRepository<Task, UUID> {

    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.assignee"
        + " WHERE t.projectId = :projectId AND t.deletedAt IS NULL"
        + " ORDER BY t.position, t.createdAt")
    List<Task> findAllByProjectId(@Param("projectId") UUID projectId);

    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.assignee"
        + " WHERE t.projectId = :projectId AND t.status = :status AND t.deletedAt IS NULL")
    List<Task> findAllByProjectIdAndStatus(
        @Param("projectId") UUID projectId, @Param("status") TaskStatus status);

    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.assignee"
        + " WHERE t.projectId = :projectId AND t.assignee.id = :assigneeId"
        + " AND t.deletedAt IS NULL")
    List<Task> findAllByProjectIdAndAssigneeId(
        @Param("projectId") UUID projectId, @Param("assigneeId") UUID assigneeId);

    @Query("SELECT t FROM Task t WHERE t.parentTaskId = :parentTaskId AND t.deletedAt IS NULL")
    List<Task> findAllByParentTaskId(@Param("parentTaskId") UUID parentTaskId);

    @Query("SELECT COUNT(t) > 0 FROM Task t"
        + " WHERE t.projectId = :projectId AND t.id = :taskId AND t.deletedAt IS NULL")
    boolean existsByProjectIdAndId(
        @Param("projectId") UUID projectId, @Param("taskId") UUID taskId);

    @Modifying
    @Query("UPDATE Task t SET t.deletedAt = :now, t.deletedBy = :deletedBy WHERE t.id = :id")
    void softDelete(@Param("id") UUID id, @Param("deletedBy") UUID deletedBy, @Param("now") Instant now);
}
