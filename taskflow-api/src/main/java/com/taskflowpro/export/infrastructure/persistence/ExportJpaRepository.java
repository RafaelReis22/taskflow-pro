package com.taskflowpro.export.infrastructure.persistence;

import com.taskflowpro.export.domain.entity.Export;
import com.taskflowpro.export.domain.enums.ExportStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExportJpaRepository extends JpaRepository<Export, UUID> {

    Optional<Export> findByIdAndOrganizationId(UUID id, UUID organizationId);

    List<Export> findAllByOrganizationIdAndRequestedByOrderByCreatedAtDesc(
        UUID organizationId, UUID requestedBy);

    long countByOrganizationIdAndStatus(UUID organizationId, ExportStatus status);
}
