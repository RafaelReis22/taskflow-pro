package com.taskflowpro.organization.application.port.out;

import com.taskflowpro.organization.domain.entity.OrgInviteLink;

import java.util.Optional;
import java.util.UUID;

public interface OrgInviteLinkRepositoryPort {

    OrgInviteLink save(OrgInviteLink link);

    Optional<OrgInviteLink> findByOrganizationId(UUID organizationId);

    Optional<OrgInviteLink> findByToken(String token);
}
