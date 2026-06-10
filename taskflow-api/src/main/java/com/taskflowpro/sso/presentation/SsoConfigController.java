package com.taskflowpro.sso.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.sso.application.dto.request.SsoConfigRequest;
import com.taskflowpro.sso.application.dto.response.SsoConfigResponse;
import com.taskflowpro.sso.application.service.SsoConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/sso")
@RequiredArgsConstructor
@Tag(name = "SSO", description = "Configuração de Single Sign-On por organização")
@SecurityRequirement(name = "bearerAuth")
public class SsoConfigController {

    private final SsoConfigService ssoConfigService;

    @GetMapping
    @Operation(summary = "Retorna configuração SSO da organização")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OWNER')")
    public ResponseEntity<ApiResponse<SsoConfigResponse>> get(@PathVariable UUID orgId) {
        return ResponseEntity.ok(ApiResponse.ok(ssoConfigService.get(orgId)));
    }

    @PutMapping
    @Operation(summary = "Salva/atualiza configuração SSO")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OWNER')")
    public ResponseEntity<ApiResponse<SsoConfigResponse>> upsert(
            @PathVariable UUID orgId,
            @Valid @RequestBody SsoConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(ssoConfigService.upsert(orgId, request)));
    }
}
