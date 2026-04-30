package com.taskflowpro.project.infrastructure.persistence;

import com.taskflowpro.project.domain.entity.Label;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LabelJpaRepository extends JpaRepository<Label, UUID> {

    List<Label> findAllByProjectId(UUID projectId);

    Optional<Label> findByProjectIdAndId(UUID projectId, UUID labelId);

    @Query("SELECT COUNT(l) > 0 FROM Label l WHERE l.project.id = :projectId"
        + " AND LOWER(l.name) = LOWER(:name)")
    boolean existsByProjectIdAndNameIgnoreCase(
        @Param("projectId") UUID projectId, @Param("name") String name);
}
