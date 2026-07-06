package com.taskflowpro.organization.application.dto.response;

import com.taskflowpro.organization.domain.entity.OrgInviteLink;

import java.time.Instant;
import java.util.UUID;

public record OrgInviteLinkResponse(
    UUID id,
    UUID organizationId,
    boolean enabled,
    Instant createdAt,
    String inviteLink
) {
    public static OrgInviteLinkResponse from(OrgInviteLink link, String inviteLink) {
        return new OrgInviteLinkResponse(
            link.getId(),
            link.getOrganization().getId(),
            link.isEnabled(),
            link.getCreatedAt(),
            inviteLink
        );
    }
}
