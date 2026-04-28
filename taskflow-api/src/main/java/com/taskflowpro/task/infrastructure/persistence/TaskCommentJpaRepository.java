package com.taskflowpro.task.infrastructure.persistence;

import com.taskflowpro.task.domain.entity.TaskComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskCommentJpaRepository extends JpaRepository<TaskComment, UUID> {

    @Query("SELECT c FROM TaskComment c JOIN FETCH c.author WHERE c.id = :id AND c.task.id = :taskId")
    Optional<TaskComment> findByIdAndTaskId(@Param("id") UUID id, @Param("taskId") UUID taskId);

    @Query("SELECT c FROM TaskComment c JOIN FETCH c.author"
        + " WHERE c.task.id = :taskId AND c.deletedAt IS NULL ORDER BY c.createdAt")
    List<TaskComment> findAllByTaskId(@Param("taskId") UUID taskId);

    @Modifying
    @Query("UPDATE TaskComment c SET c.deletedAt = :now WHERE c.id = :id")
    void softDelete(@Param("id") UUID id, @Param("now") Instant now);
}
