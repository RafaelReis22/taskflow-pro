package com.taskflowpro.organization.application.dto.response;

import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.enums.OrganizationPlan;

import java.time.Instant;
import java.util.UUID;

public record OrganizationResponse(
    UUID id,
    String name,
    String slug,
    OrganizationPlan plan,
    UUID ownerId,
    String logoUrl,
    String website,
    int maxMembers,
    int maxProjects,
    Instant createdAt
) {
    public static OrganizationResponse from(Organization org) {
        return new OrganizationResponse(
            org.getId(),
            org.getName(),
            org.getSlug(),
            org.getPlan(),
            org.getOwnerId(),
            org.getLogoUrl(),
            org.getWebsite(),
            org.getMaxMembers(),
            org.getMaxProjects(),
            org.getCreatedAt()
        );
    }
}
