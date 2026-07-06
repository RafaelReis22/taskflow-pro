package com.taskflowpro.organization.application.dto.response;

import com.taskflowpro.organization.domain.entity.OrgInviteLink;

import java.util.UUID;

public record OrgInviteLinkPreviewResponse(
    UUID organizationId,
    String organizationName
) {
    public static OrgInviteLinkPreviewResponse from(OrgInviteLink link) {
        return new OrgInviteLinkPreviewResponse(
            link.getOrganization().getId(),
            link.getOrganization().getName()
        );
    }
}
