package com.taskflowpro.attachment.infrastructure.persistence;

import com.taskflowpro.attachment.domain.entity.Attachment;
import com.taskflowpro.attachment.domain.enums.AttachmentEntityType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttachmentJpaRepository extends JpaRepository<Attachment, UUID> {

    Optional<Attachment> findByIdAndOrganizationId(UUID id, UUID organizationId);

    List<Attachment> findAllByEntityTypeAndEntityId(AttachmentEntityType entityType, UUID entityId);
}
