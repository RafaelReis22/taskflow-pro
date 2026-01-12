package com.taskflowpro.export.application.dto.response;

import com.taskflowpro.export.domain.entity.Export;
import com.taskflowpro.export.domain.enums.ExportFormat;
import com.taskflowpro.export.domain.enums.ExportStatus;

import java.time.Instant;
import java.util.UUID;

public record ExportResponse(
    UUID id,
    UUID organizationId,
    UUID projectId,
    UUID requestedBy,
    ExportFormat format,
    ExportStatus status,
    String fileName,
    Integer rowCount,
    Instant createdAt,
    Instant completedAt,
    Instant expiresAt
) {
    public static ExportResponse from(Export e) {
        return new ExportResponse(
            e.getId(),
            e.getOrganizationId(),
            e.getProjectId(),
            e.getRequestedBy(),
            e.getFormat(),
            e.getStatus(),
            e.getFileName(),
            e.getRowCount(),
            e.getCreatedAt(),
            e.getCompletedAt(),
            e.getExpiresAt()
        );
    }
}
