package com.taskflowpro.project.application.port.out;

import com.taskflowpro.project.domain.entity.Project;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectRepositoryPort {

    Project save(Project project);

    Optional<Project> findById(UUID id);

    Optional<Project> findByOrganizationIdAndSlug(UUID organizationId, String slug);

    List<Project> findAllByOrganizationId(UUID organizationId);

    boolean existsByOrganizationIdAndSlug(UUID organizationId, String slug);

    void softDelete(UUID id, UUID deletedBy);
}
