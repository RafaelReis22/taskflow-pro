package com.taskflowpro.attachment.application.dto.response;

import com.taskflowpro.attachment.domain.entity.Attachment;
import com.taskflowpro.attachment.domain.enums.AttachmentEntityType;

import java.time.Instant;
import java.util.UUID;

public record AttachmentResponse(
    UUID id,
    AttachmentEntityType entityType,
    UUID entityId,
    String originalName,
    String mimeType,
    long sizeBytes,
    UUID uploadedBy,
    Instant createdAt
) {
    public static AttachmentResponse from(Attachment a) {
        return new AttachmentResponse(
            a.getId(),
            a.getEntityType(),
            a.getEntityId(),
            a.getOriginalName(),
            a.getMimeType(),
            a.getSizeBytes(),
            a.getUploadedBy(),
            a.getCreatedAt()
        );
    }
}
