package com.taskflowpro.webhook.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.webhook.application.dto.request.CreateWebhookRequest;
import com.taskflowpro.webhook.application.dto.request.UpdateWebhookRequest;
import com.taskflowpro.webhook.application.dto.response.WebhookDeliveryResponse;
import com.taskflowpro.webhook.application.dto.response.WebhookResponse;
import com.taskflowpro.webhook.application.service.WebhookService;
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
@RequestMapping("/api/v1/organizations/{orgId}/webhooks")
@RequiredArgsConstructor
@Tag(name = "Webhooks", description = "Gerenciamento de webhooks da organização")
public class WebhookController {

    private final WebhookService webhookService;

    @GetMapping
    @Operation(summary = "Listar webhooks da organização")
    public ResponseEntity<ApiResponse<List<WebhookResponse>>> list(
            @PathVariable UUID orgId,
            @AuthenticationPrincipal String userId) {

        return ResponseEntity.ok(ApiResponse.ok(
            webhookService.list(orgId, UUID.fromString(userId))));
    }

    @GetMapping("/{webhookId}")
    @Operation(summary = "Buscar webhook por ID")
    public ResponseEntity<ApiResponse<WebhookResponse>> findById(
            @PathVariable UUID orgId,
            @PathVariable UUID webhookId,
            @AuthenticationPrincipal String userId) {

        return ResponseEntity.ok(ApiResponse.ok(
            webhookService.findById(orgId, webhookId, UUID.fromString(userId))));
    }

    @PostMapping
    @Operation(summary = "Criar webhook")
    public ResponseEntity<ApiResponse<WebhookResponse>> create(
            @PathVariable UUID orgId,
            @Valid @RequestBody CreateWebhookRequest request,
            @AuthenticationPrincipal String userId) {

        WebhookResponse response = webhookService.create(orgId, request, UUID.fromString(userId));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PutMapping("/{webhookId}")
    @Operation(summary = "Atualizar webhook")
    public ResponseEntity<ApiResponse<WebhookResponse>> update(
            @PathVariable UUID orgId,
            @PathVariable UUID webhookId,
            @Valid @RequestBody UpdateWebhookRequest request,
            @AuthenticationPrincipal String userId) {

        return ResponseEntity.ok(ApiResponse.ok(
            webhookService.update(orgId, webhookId, request, UUID.fromString(userId))));
    }

    @DeleteMapping("/{webhookId}")
    @Operation(summary = "Excluir webhook")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID orgId,
            @PathVariable UUID webhookId,
            @AuthenticationPrincipal String userId) {

        webhookService.delete(orgId, webhookId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @GetMapping("/{webhookId}/deliveries")
    @Operation(summary = "Listar histórico de entregas do webhook")
    public ResponseEntity<ApiResponse<List<WebhookDeliveryResponse>>> listDeliveries(
            @PathVariable UUID orgId,
            @PathVariable UUID webhookId,
            @AuthenticationPrincipal String userId) {

        return ResponseEntity.ok(ApiResponse.ok(
            webhookService.listDeliveries(orgId, webhookId, UUID.fromString(userId))));
    }
}
