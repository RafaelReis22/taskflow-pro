package com.taskflowpro.organization.infrastructure.persistence;

import com.taskflowpro.organization.application.port.out.OrgInviteLinkRepositoryPort;
import com.taskflowpro.organization.domain.entity.OrgInviteLink;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class OrgInviteLinkAdapter implements OrgInviteLinkRepositoryPort {

    private final OrgInviteLinkJpaRepository jpa;

    @Override
    public OrgInviteLink save(OrgInviteLink link) {
        return jpa.save(link);
    }

    @Override
    public Optional<OrgInviteLink> findByOrganizationId(UUID organizationId) {
        return jpa.findByOrganizationId(organizationId);
    }

    @Override
    public Optional<OrgInviteLink> findByToken(String token) {
        return jpa.findByToken(token);
    }
}
