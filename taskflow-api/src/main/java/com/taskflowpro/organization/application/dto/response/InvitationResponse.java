package com.taskflowpro.organization.application.dto.response;

import com.taskflowpro.organization.domain.entity.Invitation;
import com.taskflowpro.organization.domain.enums.InvitationStatus;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;

import java.time.Instant;
import java.util.UUID;

public record InvitationResponse(
    UUID id,
    UUID organizationId,
    String email,
    OrganizationMemberRole role,
    InvitationStatus status,
    Instant expiresAt,
    Instant createdAt
) {
    public static InvitationResponse from(Invitation invitation) {
        return new InvitationResponse(
            invitation.getId(),
            invitation.getOrganization().getId(),
            invitation.getEmail(),
            invitation.getRole(),
            invitation.getStatus(),
            invitation.getExpiresAt(),
            invitation.getCreatedAt()
        );
    }
}
