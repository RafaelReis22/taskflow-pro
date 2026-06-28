package com.taskflowpro.export.presentation;

import com.taskflowpro.export.application.dto.response.ExportResponse;
import com.taskflowpro.export.application.service.ExportService;
import com.taskflowpro.export.domain.enums.ExportFormat;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/projects/{projectId}/exports")
@RequiredArgsConstructor
@Tag(name = "Exportações", description = "Geração e download de exportações de tarefas em CSV e PDF")
public class ExportController {

    private final ExportService exportService;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Solicita uma nova exportação de tarefas (processamento assíncrono)")
    public ResponseEntity<ExportResponse> request(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @RequestParam ExportFormat format,
            @AuthenticationPrincipal String userId) {

        // O processamento dispara sozinho após o commit da transação
        // (ExportService.onExportRequested, via evento) — não chamar
        // processExport() aqui de novo.
        ExportResponse response = exportService.requestExport(orgId, projectId, format, UUID.fromString(userId));
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping
    @Operation(summary = "Lista as exportações solicitadas pelo usuário na organização")
    public ResponseEntity<List<ExportResponse>> list(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @AuthenticationPrincipal String userId) {

        return ResponseEntity.ok(exportService.listMyExports(orgId, UUID.fromString(userId)));
    }

    @GetMapping("/{exportId}")
    @Operation(summary = "Consulta o status de uma exportação")
    public ResponseEntity<ExportResponse> status(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID exportId,
            @AuthenticationPrincipal String userId) {

        return ResponseEntity.ok(exportService.getStatus(orgId, exportId, UUID.fromString(userId)));
    }

    @GetMapping("/{exportId}/download")
    @Operation(summary = "Faz o download do arquivo gerado (somente quando DONE e não expirado)")
    public ResponseEntity<InputStreamResource> download(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID exportId,
            @AuthenticationPrincipal String userId) {

        ExportResponse meta = exportService.getStatus(orgId, exportId, UUID.fromString(userId));
        InputStream stream = exportService.download(orgId, exportId, UUID.fromString(userId));

        String contentType = switch (meta.format()) {
            case PDF -> "application/pdf";
            case CSV -> "text/csv";
            case JSON -> "application/json";
        };
        String fileName = meta.fileName() != null ? meta.fileName() : "export-" + exportId;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment().filename(fileName).build());
        headers.setContentType(MediaType.parseMediaType(contentType));

        return ResponseEntity.ok().headers(headers).body(new InputStreamResource(stream));
    }
}
