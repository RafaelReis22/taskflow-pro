package com.taskflowpro.attachment.application.service;

import com.taskflowpro.attachment.application.dto.response.AttachmentResponse;
import com.taskflowpro.attachment.application.port.out.AttachmentRepositoryPort;
import com.taskflowpro.attachment.application.port.out.AttachmentStoragePort;
import com.taskflowpro.attachment.domain.entity.Attachment;
import com.taskflowpro.attachment.domain.enums.AttachmentEntityType;
import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.task.application.port.out.TaskRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttachmentService {

    private final AttachmentRepositoryPort attachmentRepository;
    private final AttachmentStoragePort storagePort;
    private final OrganizationMemberRepositoryPort orgMemberRepository;
    private final TaskRepositoryPort taskRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final AppProperties appProperties;

    @Transactional
    public AttachmentResponse upload(UUID orgId, AttachmentEntityType entityType, UUID entityId,
                                     MultipartFile file, UUID uploaderId) {
        assertOrgMember(orgId, uploaderId);
        validateFile(file);
        enforceStorageQuota(orgId, file.getSize());
        if (entityType == AttachmentEntityType.TASK) {
            taskRepository.findById(entityId)
                .filter(t -> !t.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada"));
        }

        String storageKey = generateStorageKey(orgId, entityType, entityId, file.getOriginalFilename());
        long fileSize = file.getSize();

        try (InputStream stream = file.getInputStream()) {
            storagePort.store(storageKey, stream, fileSize, file.getContentType());
        } catch (IOException e) {
            throw new BusinessException("Falha ao armazenar o arquivo: " + e.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR);
        }

        Attachment attachment = Attachment.builder()
            .entityType(entityType)
            .entityId(entityId)
            .organizationId(orgId)
            .originalName(file.getOriginalFilename())
            .storageKey(storageKey)
            .mimeType(file.getContentType())
            .sizeBytes(fileSize)
            .uploadedBy(uploaderId)
            .build();

        return AttachmentResponse.from(attachmentRepository.save(attachment));
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> listByEntity(UUID orgId, AttachmentEntityType entityType,
                                                 UUID entityId, UUID requesterId) {
        assertOrgMember(orgId, requesterId);
        return attachmentRepository.findAllByEntity(entityType, entityId).stream()
            .filter(a -> !a.isDeleted())
            .map(AttachmentResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public InputStream download(UUID orgId, UUID attachmentId, UUID requesterId) {
        assertOrgMember(orgId, requesterId);
        Attachment attachment = loadAttachment(attachmentId, orgId);
        return storagePort.retrieve(attachment.getStorageKey());
    }

    @Transactional
    public void delete(UUID orgId, UUID attachmentId, UUID requesterId) {
        assertOrgMember(orgId, requesterId);
        Attachment attachment = loadAttachment(attachmentId, orgId);

        boolean isOwner = attachment.isUploadedBy(requesterId);
        if (!isOwner) {
            boolean isAdmin = orgMemberRepository.findByOrganizationIdAndUserId(orgId, requesterId)
                .map(m -> m.getRole() == OrganizationMemberRole.OWNER
                       || m.getRole() == OrganizationMemberRole.ADMIN)
                .orElse(false);
            if (!isAdmin) {
                throw new BusinessException(
                    "Apenas o dono do anexo ou um administrador pode removê-lo", HttpStatus.FORBIDDEN);
            }
        }

        storagePort.delete(attachment.getStorageKey());
        attachment.softDelete(requesterId);
        attachmentRepository.save(attachment);
    }

    private Attachment loadAttachment(UUID id, UUID orgId) {
        return attachmentRepository.findByIdAndOrganizationId(id, orgId)
            .filter(a -> !a.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Anexo não encontrado"));
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException("Arquivo vazio", HttpStatus.BAD_REQUEST);
        }
        long maxSize = appProperties.getStorage().getMaxFileSizeBytes();
        if (file.getSize() > maxSize) {
            throw new BusinessException(
                "Arquivo excede o tamanho máximo de " + (maxSize / 1024 / 1024) + " MB",
                HttpStatus.BAD_REQUEST);
        }
        List<String> allowed = appProperties.getStorage().getAllowedMimeTypes();
        if (!allowed.contains(file.getContentType())) {
            throw new BusinessException(
                "Tipo de arquivo não permitido: " + file.getContentType(), HttpStatus.BAD_REQUEST);
        }
    }

    private void enforceStorageQuota(UUID orgId, long fileSize) {
        long maxBytes = subscriptionRepository.findByOrganizationId(orgId)
            .map(s -> s.getPlan().getMaxStorageBytes())
            .orElse(PlanTier.FREE.getMaxStorageBytes());

        long usedBytes = attachmentRepository.getTotalSizeByOrganization(orgId);
        if (usedBytes + fileSize > maxBytes) {
            long remainingMB = Math.max(0, maxBytes - usedBytes) / (1024 * 1024);
            throw new BusinessException(
                "Limite de storage atingido. Espaço disponível: " + remainingMB + " MB. Faça upgrade do plano.",
                HttpStatus.PAYMENT_REQUIRED);
        }
    }

    private void assertOrgMember(UUID orgId, UUID userId) {
        boolean isMember = orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId);
        if (!isMember) {
            throw new BusinessException("Acesso negado à organização", HttpStatus.FORBIDDEN);
        }
    }

    private String generateStorageKey(UUID orgId, AttachmentEntityType entityType,
                                      UUID entityId, String originalName) {
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf('.'));
        }
        return orgId + "/" + entityType.name().toLowerCase() + "/" + entityId
            + "/" + UUID.randomUUID() + ext;
    }
}
