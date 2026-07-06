package com.taskflowpro.organization.presentation;

import com.taskflowpro.organization.application.dto.response.OrgInviteLinkPreviewResponse;
import com.taskflowpro.organization.application.service.OrgInviteLinkService;
import com.taskflowpro.shared.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

// /join/* — mesmo padrão de PublicInvitationController (/invitations/preview),
// mas pro link geral da organização em vez do convite por e-mail.
@RestController
@RequestMapping("/api/v1/join")
@RequiredArgsConstructor
@Tag(name = "Link de convite", description = "Aceitar o link geral de convite da organização")
public class PublicOrgInviteLinkController {

    private final OrgInviteLinkService service;

    @GetMapping("/preview")
    @Operation(summary = "Visualizar a organização de um link de convite (sem autenticação)")
    public ResponseEntity<ApiResponse<OrgInviteLinkPreviewResponse>> preview(
            @RequestParam String token) {

        return ResponseEntity.ok(ApiResponse.ok(service.preview(token)));
    }

    @PostMapping("/accept")
    @Operation(summary = "Entrar na organização usando o link de convite (usuário autenticado)")
    public ResponseEntity<ApiResponse<Void>> accept(
            @RequestParam String token,
            @AuthenticationPrincipal String userId) {

        service.join(token, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
