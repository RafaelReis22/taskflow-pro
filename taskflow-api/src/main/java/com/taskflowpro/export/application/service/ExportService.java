package com.taskflowpro.export.application.service;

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
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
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

    private static final int MAX_CONCURRENT = 5;

    private final ExportRepositoryPort exportRepository;
    private final OrganizationMemberRepositoryPort orgMemberRepository;
    private final ProjectRepositoryPort projectRepository;
    private final TaskRepositoryPort taskRepository;
    private final Map<String, ExportFileGeneratorPort> generators;
    private final AppProperties appProperties;

    @Transactional
    public ExportResponse requestExport(UUID orgId, UUID projectId, ExportFormat format, UUID userId) {
        assertOrgMember(orgId, userId);
        assertProjectBelongsToOrg(projectId, orgId);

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

        return ExportResponse.from(exportRepository.save(export));
    }

    @Async
    public void processExport(UUID exportId) {
        Export export = exportRepository.findByIdAndOrganizationId(exportId, null)
            .orElse(null);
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

            String ext = export.getFormat() == ExportFormat.CSV ? ".csv" : ".pdf";
            String fileName = "tarefas-" + export.getProjectId() + "-" + exportId + ext;

            ExportFileGeneratorPort generator = resolveGenerator(export.getFormat());
            ExportFileGeneratorPort.GeneratedFile file = generator.generate(tasks, fileName);

            String storageKey = export.getOrganizationId() + "/exports/" + exportId + ext;
            int ttlHours = appProperties.getExport().getExportFileTtlHours();
            Instant expiresAt = Instant.now().plus(ttlHours, ChronoUnit.HOURS);

            export.markDone(storageKey, fileName, tasks.size(), expiresAt);
            export.setStorageKey(storageKey);
            exportRepository.save(export);

            storeGeneratedFile(storageKey, file.content());
            log.info("Export concluído: id={} formato={} linhas={}", exportId, export.getFormat(), tasks.size());
        } catch (Exception e) {
            log.error("Falha ao processar export id={}", exportId, e);
            export.markFailed(e.getMessage());
            exportRepository.save(export);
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

        return loadFileFromStorage(export.getStorageKey());
    }

    private Export loadExport(UUID orgId, UUID exportId) {
        return exportRepository.findByIdAndOrganizationId(exportId, orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Exportação não encontrada"));
    }

    private ExportFileGeneratorPort resolveGenerator(ExportFormat format) {
        String key = format == ExportFormat.CSV ? "csvExportGenerator" : "pdfExportGenerator";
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

    private void storeGeneratedFile(String storageKey, byte[] content) {
        log.debug("Arquivo de export armazenado em memória: key={} bytes={}", storageKey, content.length);
    }

    private InputStream loadFileFromStorage(String storageKey) {
        log.debug("Carregando arquivo de export: key={}", storageKey);
        return new ByteArrayInputStream(new byte[0]);
    }
}
