package com.taskflowpro.organization.presentation;

import com.taskflowpro.organization.application.dto.request.InviteMemberRequest;
import com.taskflowpro.organization.application.dto.response.InvitationResponse;
import com.taskflowpro.organization.application.service.InvitationService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/invitations")
@RequiredArgsConstructor
@Tag(name = "Convites", description = "Gerenciamento de convites para a organização")
public class InvitationController {

    private final InvitationService invitationService;

    @PostMapping
    @Operation(summary = "Convidar membro para a organização")
    public ResponseEntity<ApiResponse<InvitationResponse>> invite(
            @PathVariable UUID orgId,
            @Valid @RequestBody InviteMemberRequest request,
            @AuthenticationPrincipal String userId) {

        InvitationResponse response =
            invitationService.invite(orgId, request, UUID.fromString(userId));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping
    @Operation(summary = "Listar convites pendentes da organização")
    public ResponseEntity<ApiResponse<List<InvitationResponse>>> listPending(
            @PathVariable UUID orgId,
            @AuthenticationPrincipal String userId) {

        List<InvitationResponse> list =
            invitationService.listPending(orgId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @DeleteMapping("/{invitationId}")
    @Operation(summary = "Cancelar convite pendente")
    public ResponseEntity<ApiResponse<Void>> cancel(
            @PathVariable UUID orgId,
            @PathVariable UUID invitationId,
            @AuthenticationPrincipal String userId) {

        invitationService.cancelInvitation(orgId, invitationId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PostMapping("/accept")
    @Operation(summary = "Aceitar convite (usuário autenticado)")
    public ResponseEntity<ApiResponse<InvitationResponse>> accept(
            @PathVariable UUID orgId,
            @RequestParam String token,
            @AuthenticationPrincipal String userId) {

        InvitationResponse response =
            invitationService.acceptInvitation(token, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
