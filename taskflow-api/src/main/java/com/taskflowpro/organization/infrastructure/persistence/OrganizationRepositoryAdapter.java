package com.taskflowpro.organization.infrastructure.persistence;

import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class OrganizationRepositoryAdapter implements OrganizationRepositoryPort {

    private final OrganizationJpaRepository jpa;

    @Override
    public Organization save(Organization organization) {
        return jpa.save(organization);
    }

    @Override
    public Optional<Organization> findById(UUID id) {
        return jpa.findById(id).filter(o -> !o.isDeleted());
    }

    @Override
    public Optional<Organization> findBySlug(String slug) {
        return jpa.findBySlugActive(slug);
    }

    @Override
    public List<Organization> findAllByOwnerId(UUID ownerId) {
        return jpa.findAllByOwnerIdActive(ownerId);
    }

    @Override
    public boolean existsBySlug(String slug) {
        return jpa.existsBySlugActive(slug);
    }

    @Override
    @Transactional
    public void softDelete(UUID id, UUID deletedBy) {
        if (!jpa.existsById(id)) {
            throw new ResourceNotFoundException("Organização não encontrada");
        }
        jpa.softDelete(id, deletedBy, Instant.now());
    }
}
