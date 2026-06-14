package com.taskflowpro.task.application.service;

import com.taskflowpro.task.domain.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DueDateTaskRepository extends JpaRepository<Task, UUID> {

    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.assignee WHERE t.dueDate = :date AND t.deletedAt IS NULL")
    List<Task> findByDueDateAndDeletedAtIsNull(@Param("date") LocalDate date);
}
