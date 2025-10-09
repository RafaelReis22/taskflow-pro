package com.taskflowpro.organization.presentation;

import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.application.dto.request.UpdateOrganizationRequest;
import com.taskflowpro.organization.application.dto.response.OrganizationResponse;
import com.taskflowpro.organization.application.service.OrganizationService;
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
@RequestMapping("/api/v1/organizations")
@RequiredArgsConstructor
@Tag(name = "Organizações", description = "Gerenciamento de organizações")
public class OrganizationController {

    private final OrganizationService organizationService;

    @PostMapping
    @Operation(summary = "Criar organização")
    public ResponseEntity<ApiResponse<OrganizationResponse>> create(
            @Valid @RequestBody CreateOrganizationRequest request,
            @AuthenticationPrincipal String userId) {

        OrganizationResponse response = organizationService.create(request, UUID.fromString(userId));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping("/me")
    @Operation(summary = "Listar organizações do usuário autenticado")
    public ResponseEntity<ApiResponse<List<OrganizationResponse>>> listMine(
            @AuthenticationPrincipal String userId) {

        List<OrganizationResponse> list = organizationService.findUserOrganizations(UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/{orgId}")
    @Operation(summary = "Buscar organização por ID")
    public ResponseEntity<ApiResponse<OrganizationResponse>> findById(
            @PathVariable UUID orgId,
            @AuthenticationPrincipal String userId) {

        OrganizationResponse response = organizationService.findById(orgId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "Buscar organização por slug")
    public ResponseEntity<ApiResponse<OrganizationResponse>> findBySlug(
            @PathVariable String slug,
            @AuthenticationPrincipal String userId) {

        OrganizationResponse response = organizationService.findBySlug(slug, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PutMapping("/{orgId}")
    @Operation(summary = "Atualizar organização")
    public ResponseEntity<ApiResponse<OrganizationResponse>> update(
            @PathVariable UUID orgId,
            @Valid @RequestBody UpdateOrganizationRequest request,
            @AuthenticationPrincipal String userId) {

        OrganizationResponse response = organizationService.update(orgId, request, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @DeleteMapping("/{orgId}")
    @Operation(summary = "Excluir organização (soft delete)")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID orgId,
            @AuthenticationPrincipal String userId) {

        organizationService.delete(orgId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
