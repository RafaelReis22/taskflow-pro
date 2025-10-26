package com.taskflowpro.project.presentation;

import com.taskflowpro.project.application.dto.request.LabelRequest;
import com.taskflowpro.project.application.dto.response.LabelResponse;
import com.taskflowpro.project.application.service.LabelService;
import com.taskflowpro.shared.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/projects/{projectId}/labels")
@RequiredArgsConstructor
@Tag(name = "Labels", description = "Gerenciamento de labels do projeto")
public class LabelController {

    private final LabelService labelService;

    @GetMapping
    @Operation(summary = "Listar labels do projeto")
    public ResponseEntity<ApiResponse<List<LabelResponse>>> listLabels(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @AuthenticationPrincipal String userId) {

        List<LabelResponse> list = labelService.listLabels(orgId, projectId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @PostMapping
    @Operation(summary = "Criar label")
    public ResponseEntity<ApiResponse<LabelResponse>> createLabel(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @Valid @RequestBody LabelRequest request,
            @AuthenticationPrincipal String userId) {

        LabelResponse response = labelService.createLabel(orgId, projectId, request, UUID.fromString(userId));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PutMapping("/{labelId}")
    @Operation(summary = "Atualizar label")
    public ResponseEntity<ApiResponse<LabelResponse>> updateLabel(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID labelId,
            @Valid @RequestBody LabelRequest request,
            @AuthenticationPrincipal String userId) {

        LabelResponse response =
            labelService.updateLabel(orgId, projectId, labelId, request, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @DeleteMapping("/{labelId}")
    @Operation(summary = "Excluir label")
    public ResponseEntity<ApiResponse<Void>> deleteLabel(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID labelId,
            @AuthenticationPrincipal String userId) {

        labelService.deleteLabel(orgId, projectId, labelId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
