package com.taskflowpro.export.application.port.out;

import com.taskflowpro.export.domain.entity.Export;
import com.taskflowpro.export.domain.enums.ExportStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExportRepositoryPort {
    Export save(Export export);
    Optional<Export> findById(UUID id);
    Optional<Export> findByIdAndOrganizationId(UUID id, UUID organizationId);
    List<Export> findAllByOrganizationIdAndRequestedBy(UUID organizationId, UUID userId);
    long countByOrganizationIdAndStatus(UUID organizationId, ExportStatus status);
}
