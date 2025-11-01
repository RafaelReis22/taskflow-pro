package com.taskflowpro.project.infrastructure.persistence;

import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Project;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProjectRepositoryAdapter implements ProjectRepositoryPort {

    private final ProjectJpaRepository jpa;

    @Override
    public Project save(Project project) {
        return jpa.save(project);
    }

    @Override
    public Optional<Project> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<Project> findByOrganizationIdAndSlug(UUID organizationId, String slug) {
        return jpa.findByOrganizationIdAndSlug(organizationId, slug);
    }

    @Override
    public List<Project> findAllByOrganizationId(UUID organizationId) {
        return jpa.findAllByOrganizationId(organizationId);
    }

    @Override
    public boolean existsByOrganizationIdAndSlug(UUID organizationId, String slug) {
        return jpa.existsByOrganizationIdAndSlug(organizationId, slug);
    }

    @Override
    public void softDelete(UUID id, UUID deletedBy) {
        jpa.softDelete(id, deletedBy);
    }
}
