package com.taskflowpro.shared.search.application;

import com.taskflowpro.task.domain.entity.Task;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface TaskSearchJpaRepository extends JpaRepository<Task, UUID> {

    @Query(value = """
        SELECT t.* FROM tasks t
        INNER JOIN projects p ON p.id = t.project_id
        WHERE p.organization_id = :orgId
          AND t.deleted_at IS NULL
          AND (LOWER(t.title) LIKE :pattern OR LOWER(t.description) LIKE :pattern)
        ORDER BY t.updated_at DESC
        """, nativeQuery = true,
        countQuery = """
        SELECT COUNT(*) FROM tasks t
        INNER JOIN projects p ON p.id = t.project_id
        WHERE p.organization_id = :orgId
          AND t.deleted_at IS NULL
          AND (LOWER(t.title) LIKE :pattern OR LOWER(t.description) LIKE :pattern)
        """)
    List<Task> searchByOrg(@Param("orgId") UUID orgId,
                           @Param("pattern") String pattern,
                           Pageable pageable);
}
