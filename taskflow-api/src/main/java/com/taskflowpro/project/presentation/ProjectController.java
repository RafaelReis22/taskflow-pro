package com.taskflowpro.project.presentation;

import com.taskflowpro.project.application.dto.request.CreateProjectRequest;
import com.taskflowpro.project.application.dto.request.UpdateProjectRequest;
import com.taskflowpro.project.application.dto.response.ProjectResponse;
import com.taskflowpro.project.application.service.ProjectService;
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
@RequestMapping("/api/v1/organizations/{orgId}/projects")
@RequiredArgsConstructor
@Tag(name = "Projetos", description = "Gerenciamento de projetos da organização")
public class ProjectController {

    private final ProjectService projectService;

    @PostMapping
    @Operation(summary = "Criar projeto")
    public ResponseEntity<ApiResponse<ProjectResponse>> create(
            @PathVariable UUID orgId,
            @Valid @RequestBody CreateProjectRequest request,
            @AuthenticationPrincipal String userId) {

        ProjectResponse response = projectService.create(orgId, request, UUID.fromString(userId));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping
    @Operation(summary = "Listar projetos da organização")
    public ResponseEntity<ApiResponse<List<ProjectResponse>>> listAll(
            @PathVariable UUID orgId,
            @AuthenticationPrincipal String userId) {

        List<ProjectResponse> list = projectService.findAllByOrganization(orgId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/{projectId}")
    @Operation(summary = "Buscar projeto por ID")
    public ResponseEntity<ApiResponse<ProjectResponse>> findById(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @AuthenticationPrincipal String userId) {

        ProjectResponse response = projectService.findById(orgId, projectId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "Buscar projeto por slug")
    public ResponseEntity<ApiResponse<ProjectResponse>> findBySlug(
            @PathVariable UUID orgId,
            @PathVariable String slug,
            @AuthenticationPrincipal String userId) {

        ProjectResponse response = projectService.findBySlug(orgId, slug, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PutMapping("/{projectId}")
    @Operation(summary = "Atualizar projeto")
    public ResponseEntity<ApiResponse<ProjectResponse>> update(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @Valid @RequestBody UpdateProjectRequest request,
            @AuthenticationPrincipal String userId) {

        ProjectResponse response = projectService.update(orgId, projectId, request, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/{projectId}/archive")
    @Operation(summary = "Arquivar projeto")
    public ResponseEntity<ApiResponse<Void>> archive(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @AuthenticationPrincipal String userId) {

        projectService.archive(orgId, projectId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PostMapping("/{projectId}/restore")
    @Operation(summary = "Restaurar projeto arquivado")
    public ResponseEntity<ApiResponse<Void>> restore(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @AuthenticationPrincipal String userId) {

        projectService.restore(orgId, projectId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @DeleteMapping("/{projectId}")
    @Operation(summary = "Excluir projeto (soft delete)")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @AuthenticationPrincipal String userId) {

        projectService.delete(orgId, projectId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
