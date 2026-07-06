package com.taskflowpro.organization.infrastructure.persistence;

import com.taskflowpro.organization.domain.entity.OrgInviteLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrgInviteLinkJpaRepository extends JpaRepository<OrgInviteLink, UUID> {

    Optional<OrgInviteLink> findByOrganizationId(UUID organizationId);

    Optional<OrgInviteLink> findByToken(String token);
}
