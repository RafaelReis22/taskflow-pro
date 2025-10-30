package com.taskflowpro.project.presentation;

import com.taskflowpro.project.application.dto.request.AddProjectMemberRequest;
import com.taskflowpro.project.application.dto.request.UpdateProjectMemberRoleRequest;
import com.taskflowpro.project.application.dto.response.ProjectMemberResponse;
import com.taskflowpro.project.application.service.ProjectMemberService;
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
@RequestMapping("/api/v1/organizations/{orgId}/projects/{projectId}/members")
@RequiredArgsConstructor
@Tag(name = "Membros do Projeto", description = "Gerenciamento de membros de projeto")
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;

    @GetMapping
    @Operation(summary = "Listar membros do projeto")
    public ResponseEntity<ApiResponse<List<ProjectMemberResponse>>> listMembers(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @AuthenticationPrincipal String userId) {

        List<ProjectMemberResponse> list =
            projectMemberService.listMembers(orgId, projectId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @PostMapping
    @Operation(summary = "Adicionar membro ao projeto")
    public ResponseEntity<ApiResponse<ProjectMemberResponse>> addMember(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @Valid @RequestBody AddProjectMemberRequest request,
            @AuthenticationPrincipal String userId) {

        ProjectMemberResponse response =
            projectMemberService.addMember(orgId, projectId, request, UUID.fromString(userId));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PutMapping("/{targetUserId}")
    @Operation(summary = "Atualizar papel do membro")
    public ResponseEntity<ApiResponse<ProjectMemberResponse>> updateRole(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID targetUserId,
            @Valid @RequestBody UpdateProjectMemberRoleRequest request,
            @AuthenticationPrincipal String userId) {

        ProjectMemberResponse response = projectMemberService.updateRole(
            orgId, projectId, targetUserId, request, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @DeleteMapping("/{targetUserId}")
    @Operation(summary = "Remover membro do projeto")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID targetUserId,
            @AuthenticationPrincipal String userId) {

        projectMemberService.removeMember(orgId, projectId, targetUserId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @DeleteMapping("/me")
    @Operation(summary = "Sair do projeto")
    public ResponseEntity<ApiResponse<Void>> leaveProject(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @AuthenticationPrincipal String userId) {

        projectMemberService.leaveProject(orgId, projectId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
