package com.taskflowpro.organization.presentation;

import com.taskflowpro.organization.application.dto.response.OrgInviteLinkResponse;
import com.taskflowpro.organization.application.service.OrgInviteLinkService;
import com.taskflowpro.shared.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/invite-link")
@RequiredArgsConstructor
@Tag(name = "Link de convite", description = "Link geral e reutilizável de convite da organização")
public class OrgInviteLinkController {

    private final OrgInviteLinkService service;

    @GetMapping
    @Operation(summary = "Obtém o link de convite da organização (cria se ainda não existir)")
    public ResponseEntity<ApiResponse<OrgInviteLinkResponse>> getOrCreate(
            @PathVariable UUID orgId,
            @AuthenticationPrincipal String userId) {

        return ResponseEntity.ok(ApiResponse.ok(service.getOrCreate(orgId, UUID.fromString(userId))));
    }

    @PostMapping("/regenerate")
    @Operation(summary = "Regenera o link, invalidando o anterior")
    public ResponseEntity<ApiResponse<OrgInviteLinkResponse>> regenerate(
            @PathVariable UUID orgId,
            @AuthenticationPrincipal String userId) {

        return ResponseEntity.ok(ApiResponse.ok(service.regenerate(orgId, UUID.fromString(userId))));
    }

    @PutMapping("/enabled")
    @Operation(summary = "Ativa ou desativa o link sem trocar o token")
    public ResponseEntity<ApiResponse<OrgInviteLinkResponse>> setEnabled(
            @PathVariable UUID orgId,
            @RequestBody Map<String, Boolean> body,
            @AuthenticationPrincipal String userId) {

        boolean enabled = Boolean.TRUE.equals(body.get("enabled"));
        return ResponseEntity.ok(
            ApiResponse.ok(service.setEnabled(orgId, UUID.fromString(userId), enabled)));
    }
}
