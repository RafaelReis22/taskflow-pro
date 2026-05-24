package com.taskflowpro.attachment.infrastructure.persistence;

import com.taskflowpro.attachment.application.port.out.AttachmentRepositoryPort;
import com.taskflowpro.attachment.domain.entity.Attachment;
import com.taskflowpro.attachment.domain.enums.AttachmentEntityType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AttachmentRepositoryAdapter implements AttachmentRepositoryPort {

    private final AttachmentJpaRepository jpa;

    @Override
    public Attachment save(Attachment attachment) {
        return jpa.save(attachment);
    }

    @Override
    public Optional<Attachment> findByIdAndOrganizationId(UUID id, UUID organizationId) {
        return jpa.findByIdAndOrganizationId(id, organizationId);
    }

    @Override
    public List<Attachment> findAllByEntity(AttachmentEntityType entityType, UUID entityId) {
        return jpa.findAllByEntityTypeAndEntityId(entityType, entityId);
    }

    @Override
    public long getTotalSizeByOrganization(UUID organizationId) {
        return jpa.sumSizeByOrganizationId(organizationId);
    }
}
