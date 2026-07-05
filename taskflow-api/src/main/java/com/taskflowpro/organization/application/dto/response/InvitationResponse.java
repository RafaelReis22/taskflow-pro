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
    Instant createdAt,
    String inviteLink
) {
    public static InvitationResponse from(Invitation invitation) {
        return from(invitation, null);
    }

    // inviteLink só é reconstruível no momento da criação — o token bruto
    // não é persistido (só o hash), então em qualquer outro lugar que
    // recarregue o convite do banco (listagem de pendentes, etc.) esse
    // campo vem nulo de propósito, não dá pra reobter o link depois.
    public static InvitationResponse from(Invitation invitation, String inviteLink) {
        return new InvitationResponse(
            invitation.getId(),
            invitation.getOrganization().getId(),
            invitation.getEmail(),
            invitation.getRole(),
            invitation.getStatus(),
            invitation.getExpiresAt(),
            invitation.getCreatedAt(),
            inviteLink
        );
    }
}
