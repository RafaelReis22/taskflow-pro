package com.taskflowpro.shared.search.dto;

import com.taskflowpro.project.domain.entity.Project;

import java.util.UUID;

public record ProjectSearchResult(
    UUID id,
    String name,
    String slug,
    String description,
    UUID organizationId
) {
    public static ProjectSearchResult from(Project p) {
        return new ProjectSearchResult(
            p.getId(), p.getName(), p.getSlug(),
            p.getDescription(), p.getOrganizationId()
        );
    }
}
