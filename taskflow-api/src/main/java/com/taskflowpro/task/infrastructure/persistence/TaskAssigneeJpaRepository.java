package com.taskflowpro.task.infrastructure.persistence;

import com.taskflowpro.task.domain.entity.TaskAssignee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskAssigneeJpaRepository extends JpaRepository<TaskAssignee, UUID> {

    @Query("SELECT a FROM TaskAssignee a JOIN FETCH a.user WHERE a.task.id = :taskId AND a.user.id = :userId")
    Optional<TaskAssignee> findByTaskIdAndUserId(@Param("taskId") UUID taskId, @Param("userId") UUID userId);

    @Query("SELECT a FROM TaskAssignee a JOIN FETCH a.user WHERE a.task.id = :taskId")
    List<TaskAssignee> findAllByTaskId(@Param("taskId") UUID taskId);

    boolean existsByTaskIdAndUserId(UUID taskId, UUID userId);
}
