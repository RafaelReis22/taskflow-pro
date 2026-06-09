package com.taskflowpro.apikey.presentation;

import com.taskflowpro.apikey.application.dto.response.ApiKeyCreatedResponse;
import com.taskflowpro.apikey.application.dto.response.ApiKeyResponse;
import com.taskflowpro.apikey.application.service.ApiKeyService;
import com.taskflowpro.shared.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/api-keys")
@RequiredArgsConstructor
@Tag(name = "API Keys", description = "Personal Access Tokens para acesso à API")
@SecurityRequirement(name = "bearerAuth")
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    @PostMapping
    @Operation(summary = "Criar nova API key")
    public ResponseEntity<ApiResponse<ApiKeyCreatedResponse>> create(
            @PathVariable UUID orgId,
            @AuthenticationPrincipal String userId,
            @RequestParam String name,
            @RequestParam(required = false) String[] scopes,
            @RequestParam(required = false) Integer expiresInDays) {
        ApiKeyCreatedResponse result = apiKeyService.create(
            orgId, UUID.fromString(userId), name, scopes, expiresInDays);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping
    @Operation(summary = "Listar API keys da organização")
    public ResponseEntity<ApiResponse<List<ApiKeyResponse>>> list(@PathVariable UUID orgId) {
        return ResponseEntity.ok(ApiResponse.ok(apiKeyService.list(orgId)));
    }

    @DeleteMapping("/{keyId}")
    @Operation(summary = "Revogar API key")
    public ResponseEntity<ApiResponse<Void>> revoke(
            @PathVariable UUID orgId,
            @PathVariable UUID keyId) {
        apiKeyService.revoke(keyId, orgId);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
