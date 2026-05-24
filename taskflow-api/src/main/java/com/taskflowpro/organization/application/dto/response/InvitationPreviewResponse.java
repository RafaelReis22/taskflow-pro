package com.taskflowpro.organization.application.dto.response;

import com.taskflowpro.organization.domain.entity.Invitation;

import java.util.UUID;

public record InvitationPreviewResponse(
    UUID organizationId,
    String organizationName,
    String email,
    String role
) {
    public static InvitationPreviewResponse from(Invitation invitation) {
        return new InvitationPreviewResponse(
            invitation.getOrganization().getId(),
            invitation.getOrganization().getName(),
            invitation.getEmail(),
            invitation.getRole().name()
        );
    }
}
