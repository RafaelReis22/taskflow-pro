package com.taskflowpro.export.application.service;

import com.taskflowpro.attachment.application.port.out.AttachmentStoragePort;
import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.export.application.dto.response.ExportResponse;
import com.taskflowpro.export.application.port.out.ExportFileGeneratorPort;
import com.taskflowpro.export.application.port.out.ExportRepositoryPort;
import com.taskflowpro.export.domain.entity.Export;
import com.taskflowpro.export.domain.enums.ExportFormat;
import com.taskflowpro.export.domain.enums.ExportStatus;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.task.application.port.out.TaskRepositoryPort;
import com.taskflowpro.task.domain.entity.Task;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExportService {

    private final ExportRepositoryPort exportRepository;
    private final OrganizationMemberRepositoryPort orgMemberRepository;
    private final ProjectRepositoryPort projectRepository;
    private final TaskRepositoryPort taskRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final AttachmentStoragePort storagePort;
    private final Map<String, ExportFileGeneratorPort> generators;
    private final AppProperties appProperties;
    private final ApplicationEventPublisher eventPublisher;

    public record ExportRequestedEvent(UUID exportId) {}

    @Transactional
    public ExportResponse requestExport(UUID orgId, UUID projectId, ExportFormat format, UUID userId) {
        assertOrgMember(orgId, userId);
        assertProjectBelongsToOrg(projectId, orgId);
        assertPlanAllowsFormat(orgId, format);

        long running = exportRepository.countByOrganizationIdAndStatus(orgId, ExportStatus.PROCESSING)
            + exportRepository.countByOrganizationIdAndStatus(orgId, ExportStatus.PENDING);
        int maxConcurrent = appProperties.getExport().getMaxConcurrentExportsPerOrg();
        if (running >= maxConcurrent) {
            throw new BusinessException(
                "Limite de exportações simultâneas atingido. Aguarde e tente novamente.",
                HttpStatus.TOO_MANY_REQUESTS);
        }

        Export export = Export.builder()
            .organizationId(orgId)
            .projectId(projectId)
            .requestedBy(userId)
            .format(format)
            .status(ExportStatus.PENDING)
            .build();

        Export saved = exportRepository.save(export);
        // Publica o evento em vez de chamar processExport() direto: o
        // listener só dispara DEPOIS que esta transação commitar (AFTER_COMMIT),
        // senão a thread assíncrona tenta ler o export do banco antes da
        // linha existir de verdade, e nunca encontra nada pra processar.
        eventPublisher.publishEvent(new ExportRequestedEvent(saved.getId()));

        return ExportResponse.from(saved);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onExportRequested(ExportRequestedEvent event) {
        processExport(event.exportId());
    }

    public void processExport(UUID exportId) {
        Export export = exportRepository.findById(exportId).orElse(null);
        if (export == null) {
            log.warn("Export não encontrado para processamento: id={}", exportId);
            return;
        }

        export.markProcessing();
        exportRepository.save(export);

        try {
            List<Task> tasks = taskRepository.findAllByProjectId(export.getProjectId()).stream()
                .filter(t -> !t.isDeleted())
                .toList();

            String ext = extensionFor(export.getFormat());
            String fileName = "tarefas-" + export.getProjectId() + "-" + exportId + ext;

            ExportFileGeneratorPort generator = resolveGenerator(export.getFormat());
            ExportFileGeneratorPort.GeneratedFile file = generator.generate(tasks, fileName);

            String storageKey = export.getOrganizationId() + "/exports/" + exportId + ext;
            storeGeneratedFile(storageKey, file.content(), file.mimeType());

            int ttlHours = appProperties.getExport().getExportFileTtlHours();
            Instant expiresAt = Instant.now().plus(ttlHours, ChronoUnit.HOURS);

            export.markDone(storageKey, fileName, tasks.size(), expiresAt);
            exportRepository.save(export);

            log.info("Export concluído: id={} formato={} linhas={}", exportId, export.getFormat(), tasks.size());
        } catch (Exception e) {
            log.error("Falha ao processar export id={}", exportId, e);
            export.markFailed(e.getMessage());
            exportRepository.save(export);
        }
    }

    private String extensionFor(ExportFormat format) {
        return switch (format) {
            case CSV -> ".csv";
            case PDF -> ".pdf";
            case JSON -> ".json";
        };
    }

    private void storeGeneratedFile(String storageKey, byte[] content, String mimeType) {
        try (InputStream stream = new ByteArrayInputStream(content)) {
            storagePort.store(storageKey, stream, content.length, mimeType);
        } catch (IOException e) {
            throw new BusinessException("Erro ao armazenar arquivo de exportação: " + e.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void assertPlanAllowsFormat(UUID orgId, ExportFormat format) {
        if (format == ExportFormat.JSON) {
            return;
        }
        PlanTier plan = subscriptionRepository.findByOrganizationId(orgId)
            .map(sub -> sub.getPlan())
            .orElse(PlanTier.FREE);
        if (plan == PlanTier.FREE) {
            throw new BusinessException(
                "Exportação em " + format + " é um recurso Pro. No plano gratuito, exporte em JSON.",
                HttpStatus.PAYMENT_REQUIRED);
        }
    }

    @Transactional(readOnly = true)
    public ExportResponse getStatus(UUID orgId, UUID exportId, UUID userId) {
        assertOrgMember(orgId, userId);
        Export export = loadExport(orgId, exportId);
        return ExportResponse.from(export);
    }

    @Transactional(readOnly = true)
    public List<ExportResponse> listMyExports(UUID orgId, UUID userId) {
        assertOrgMember(orgId, userId);
        return exportRepository.findAllByOrganizationIdAndRequestedBy(orgId, userId).stream()
            .map(ExportResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public InputStream download(UUID orgId, UUID exportId, UUID userId) {
        assertOrgMember(orgId, userId);
        Export export = loadExport(orgId, exportId);

        if (!export.isDownloadable()) {
            throw new BusinessException(
                "Exportação não está disponível para download. Status: " + export.getStatus(),
                HttpStatus.CONFLICT);
        }

        return storagePort.retrieve(export.getStorageKey());
    }

    private Export loadExport(UUID orgId, UUID exportId) {
        return exportRepository.findByIdAndOrganizationId(exportId, orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Exportação não encontrada"));
    }

    private ExportFileGeneratorPort resolveGenerator(ExportFormat format) {
        String key = switch (format) {
            case CSV -> "csvExportGenerator";
            case PDF -> "pdfExportGenerator";
            case JSON -> "jsonExportGenerator";
        };
        ExportFileGeneratorPort generator = generators.get(key);
        if (generator == null) {
            throw new IllegalStateException("Gerador não disponível para o formato: " + format);
        }
        return generator;
    }

    private void assertOrgMember(UUID orgId, UUID userId) {
        boolean isMember = orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId);
        if (!isMember) {
            throw new BusinessException("Acesso negado à organização", HttpStatus.FORBIDDEN);
        }
    }

    private void assertProjectBelongsToOrg(UUID projectId, UUID orgId) {
        projectRepository.findById(projectId)
            .filter(p -> !p.isDeleted() && p.getOrganizationId().equals(orgId))
            .orElseThrow(() -> new ResourceNotFoundException("Projeto não encontrado na organização"));
    }

}
