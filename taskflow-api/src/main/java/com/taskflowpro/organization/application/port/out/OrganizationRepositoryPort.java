package com.taskflowpro.organization.application.port.out;

import com.taskflowpro.organization.domain.entity.Organization;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationRepositoryPort {

    Organization save(Organization organization);

    Optional<Organization> findById(UUID id);

    Optional<Organization> findBySlug(String slug);

    List<Organization> findAllByOwnerId(UUID ownerId);

    boolean existsBySlug(String slug);

    void softDelete(UUID id, UUID deletedBy);
}
