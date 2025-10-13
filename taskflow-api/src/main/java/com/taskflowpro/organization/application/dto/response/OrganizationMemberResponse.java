package com.taskflowpro.organization.application.dto.response;

import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;

import java.time.Instant;
import java.util.UUID;

public record OrganizationMemberResponse(
    UUID id,
    UUID userId,
    String firstName,
    String lastName,
    String email,
    OrganizationMemberRole role,
    Instant joinedAt
) {
    public static OrganizationMemberResponse from(OrganizationMember member) {
        return new OrganizationMemberResponse(
            member.getId(),
            member.getUser().getId(),
            member.getUser().getFirstName(),
            member.getUser().getLastName(),
            member.getUser().getEmail(),
            member.getRole(),
            member.getJoinedAt()
        );
    }
}
