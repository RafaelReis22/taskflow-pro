package com.taskflowpro.attachment.application.port.out;

import com.taskflowpro.attachment.domain.entity.Attachment;
import com.taskflowpro.attachment.domain.enums.AttachmentEntityType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttachmentRepositoryPort {
    Attachment save(Attachment attachment);
    Optional<Attachment> findByIdAndOrganizationId(UUID id, UUID organizationId);
    List<Attachment> findAllByEntity(AttachmentEntityType entityType, UUID entityId);
    long getTotalSizeByOrganization(UUID organizationId);
}
