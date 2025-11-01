package com.taskflowpro.project.application.dto.response;

import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.enums.ProjectStatus;
import com.taskflowpro.project.domain.enums.ProjectVisibility;

import java.time.Instant;
import java.util.UUID;

public record ProjectResponse(
    UUID id,
    UUID organizationId,
    UUID ownerId,
    String name,
    String slug,
    String description,
    ProjectStatus status,
    ProjectVisibility visibility,
    String coverImageUrl,
    Instant createdAt,
    Instant updatedAt
) {
    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
            project.getId(),
            project.getOrganizationId(),
            project.getOwnerId(),
            project.getName(),
            project.getSlug(),
            project.getDescription(),
            project.getStatus(),
            project.getVisibility(),
            project.getCoverImageUrl(),
            project.getCreatedAt(),
            project.getUpdatedAt()
        );
    }
}
