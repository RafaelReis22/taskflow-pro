package com.taskflowpro.organization.infrastructure.persistence;

import com.taskflowpro.organization.application.port.out.InvitationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Invitation;
import com.taskflowpro.organization.domain.enums.InvitationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class InvitationAdapter implements InvitationRepositoryPort {

    private final InvitationJpaRepository jpa;

    @Override
    public Invitation save(Invitation invitation) {
        return jpa.save(invitation);
    }

    @Override
    public Optional<Invitation> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<Invitation> findByTokenHash(String tokenHash) {
        return jpa.findByTokenHash(tokenHash);
    }

    @Override
    public Optional<Invitation> findPendingByEmailAndOrganization(String emailNormalized, UUID organizationId) {
        return jpa.findPendingByEmailAndOrganization(emailNormalized, organizationId, Instant.now());
    }

    @Override
    public List<Invitation> findAllByOrganizationId(UUID organizationId) {
        return jpa.findAllByOrganizationId(organizationId);
    }

    @Override
    public List<Invitation> findAllByOrganizationIdAndStatus(UUID organizationId, InvitationStatus status) {
        return jpa.findAllByOrganizationIdAndStatus(organizationId, status);
    }

    @Override
    @Transactional
    public void expireStaleInvitations() {
        jpa.expireStaleInvitations(Instant.now());
    }
}
