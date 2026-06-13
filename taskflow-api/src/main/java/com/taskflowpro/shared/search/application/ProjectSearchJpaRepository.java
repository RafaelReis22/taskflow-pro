package com.taskflowpro.shared.search.application;

import com.taskflowpro.project.domain.entity.Project;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ProjectSearchJpaRepository extends JpaRepository<Project, UUID> {

    @Query("SELECT p FROM Project p WHERE p.organizationId = :orgId AND p.deletedAt IS NULL"
        + " AND (LOWER(p.name) LIKE :pattern OR LOWER(p.description) LIKE :pattern)"
        + " ORDER BY p.updatedAt DESC")
    List<Project> searchByOrg(@Param("orgId") UUID orgId,
                              @Param("pattern") String pattern,
                              Pageable pageable);
}
