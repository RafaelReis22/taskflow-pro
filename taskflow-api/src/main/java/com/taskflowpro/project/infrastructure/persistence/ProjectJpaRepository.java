package com.taskflowpro.project.infrastructure.persistence;

import com.taskflowpro.project.domain.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectJpaRepository extends JpaRepository<Project, UUID> {

    @Query("SELECT p FROM Project p WHERE p.organizationId = :orgId AND p.slug = :slug"
        + " AND p.deletedAt IS NULL")
    Optional<Project> findByOrganizationIdAndSlug(
        @Param("orgId") UUID orgId, @Param("slug") String slug);

    List<Project> findAllByOrganizationId(UUID organizationId);

    @Query("SELECT COUNT(p) > 0 FROM Project p WHERE p.organizationId = :orgId"
        + " AND p.slug = :slug AND p.deletedAt IS NULL")
    boolean existsByOrganizationIdAndSlug(
        @Param("orgId") UUID orgId, @Param("slug") String slug);

    @Modifying
    @Query("UPDATE Project p SET p.deletedAt = CURRENT_TIMESTAMP,"
        + " p.updatedBy = :deletedBy WHERE p.id = :id")
    void softDelete(@Param("id") UUID id, @Param("deletedBy") UUID deletedBy);
}
