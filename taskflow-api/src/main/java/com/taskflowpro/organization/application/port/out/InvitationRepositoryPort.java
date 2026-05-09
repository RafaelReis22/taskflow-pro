package com.taskflowpro.organization.application.port.out;

import com.taskflowpro.organization.domain.entity.Invitation;
import com.taskflowpro.organization.domain.enums.InvitationStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvitationRepositoryPort {

    Invitation save(Invitation invitation);

    Optional<Invitation> findById(UUID id);

    Optional<Invitation> findByTokenHash(String tokenHash);

    Optional<Invitation> findPendingByEmailAndOrganization(String emailNormalized, UUID organizationId);

    List<Invitation> findAllByOrganizationId(UUID organizationId);

    List<Invitation> findAllByOrganizationIdAndStatus(UUID organizationId, InvitationStatus status);

    void expireStaleInvitations();
}
