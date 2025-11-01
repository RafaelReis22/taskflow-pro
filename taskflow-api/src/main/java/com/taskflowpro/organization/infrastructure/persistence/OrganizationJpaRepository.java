package com.taskflowpro.organization.infrastructure.persistence;

import com.taskflowpro.organization.domain.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationJpaRepository extends JpaRepository<Organization, UUID> {

    @Query("SELECT o FROM Organization o WHERE o.slug = :slug AND o.deletedAt IS NULL")
    Optional<Organization> findBySlugActive(@Param("slug") String slug);

    @Query("SELECT o FROM Organization o WHERE o.ownerId = :ownerId AND o.deletedAt IS NULL")
    List<Organization> findAllByOwnerIdActive(@Param("ownerId") UUID ownerId);

    @Query("SELECT COUNT(o) > 0 FROM Organization o WHERE o.slug = :slug AND o.deletedAt IS NULL")
    boolean existsBySlugActive(@Param("slug") String slug);

    @Modifying
    @Query("UPDATE Organization o SET o.deletedAt = :now, o.updatedBy = :deletedBy WHERE o.id = :id")
    void softDelete(@Param("id") UUID id, @Param("deletedBy") UUID deletedBy, @Param("now") Instant now);
}
