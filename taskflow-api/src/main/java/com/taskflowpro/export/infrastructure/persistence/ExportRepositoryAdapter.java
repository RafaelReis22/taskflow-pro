package com.taskflowpro.export.infrastructure.persistence;

import com.taskflowpro.export.application.port.out.ExportRepositoryPort;
import com.taskflowpro.export.domain.entity.Export;
import com.taskflowpro.export.domain.enums.ExportStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ExportRepositoryAdapter implements ExportRepositoryPort {

    private final ExportJpaRepository jpa;

    @Override
    public Export save(Export export) {
        return jpa.save(export);
    }

    @Override
    public Optional<Export> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<Export> findByIdAndOrganizationId(UUID id, UUID organizationId) {
        return jpa.findByIdAndOrganizationId(id, organizationId);
    }

    @Override
    public List<Export> findAllByOrganizationIdAndRequestedBy(UUID organizationId, UUID userId) {
        return jpa.findAllByOrganizationIdAndRequestedByOrderByCreatedAtDesc(organizationId, userId);
    }

    @Override
    public long countByOrganizationIdAndStatus(UUID organizationId, ExportStatus status) {
        return jpa.countByOrganizationIdAndStatus(organizationId, status);
    }
}
