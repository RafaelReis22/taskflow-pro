package com.taskflowpro.project.application.dto.response;

import com.taskflowpro.project.domain.entity.ProjectMember;
import com.taskflowpro.project.domain.enums.ProjectMemberRole;

import java.time.Instant;
import java.util.UUID;

public record ProjectMemberResponse(
    UUID id,
    UUID userId,
    String firstName,
    String lastName,
    String email,
    ProjectMemberRole role,
    Instant joinedAt
) {
    public static ProjectMemberResponse from(ProjectMember member) {
        return new ProjectMemberResponse(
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
