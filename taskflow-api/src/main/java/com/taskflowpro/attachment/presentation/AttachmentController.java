package com.taskflowpro.attachment.presentation;

import com.taskflowpro.attachment.application.dto.response.AttachmentResponse;
import com.taskflowpro.attachment.application.service.AttachmentService;
import com.taskflowpro.attachment.domain.enums.AttachmentEntityType;
import com.taskflowpro.shared.response.ApiResponse;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/attachments/{entityType}/{entityId}")
@RequiredArgsConstructor
@Tag(name = "Anexos", description = "Upload, download e remoção de anexos em tarefas e comentários")
public class AttachmentController {

    private final AttachmentService attachmentService;

    @GetMapping
    @Operation(summary = "Lista os anexos de uma entidade")
    public ResponseEntity<ApiResponse<List<AttachmentResponse>>> list(
            @PathVariable UUID orgId,
            @PathVariable AttachmentEntityType entityType,
            @PathVariable UUID entityId,
            @AuthenticationPrincipal String userId) {

        List<AttachmentResponse> attachments = attachmentService.listByEntity(
            orgId, entityType, entityId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(attachments));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Faz upload de um anexo")
    public ResponseEntity<ApiResponse<AttachmentResponse>> upload(
            @PathVariable UUID orgId,
            @PathVariable AttachmentEntityType entityType,
            @PathVariable UUID entityId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal String userId) {

        AttachmentResponse response = attachmentService.upload(
            orgId, entityType, entityId, file, UUID.fromString(userId));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping("/{attachmentId}/download")
    @Operation(summary = "Faz download de um anexo")
    public ResponseEntity<InputStreamResource> download(
            @PathVariable UUID orgId,
            @PathVariable AttachmentEntityType entityType,
            @PathVariable UUID entityId,
            @PathVariable UUID attachmentId,
            @AuthenticationPrincipal String userId) {

        InputStream stream = attachmentService.download(orgId, attachmentId, UUID.fromString(userId));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(
            ContentDisposition.attachment().filename("attachment-" + attachmentId).build());
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);

        return ResponseEntity.ok().headers(headers).body(new InputStreamResource(stream));
    }

    @DeleteMapping("/{attachmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove um anexo (soft delete)")
    public ResponseEntity<Void> delete(
            @PathVariable UUID orgId,
            @PathVariable AttachmentEntityType entityType,
            @PathVariable UUID entityId,
            @PathVariable UUID attachmentId,
            @AuthenticationPrincipal String userId) {

        attachmentService.delete(orgId, attachmentId, UUID.fromString(userId));
        return ResponseEntity.noContent().build();
    }
}
