package com.taskflowpro.organization.presentation;

import com.taskflowpro.organization.application.dto.response.InvitationPreviewResponse;
import com.taskflowpro.organization.application.service.InvitationService;
import com.taskflowpro.shared.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invitations")
@RequiredArgsConstructor
@Tag(name = "Convites Públicos", description = "Endpoints públicos para visualização de convites")
public class PublicInvitationController {

    private final InvitationService invitationService;

    @GetMapping("/preview")
    @Operation(summary = "Visualizar detalhes do convite pelo token (sem autenticação)")
    public ResponseEntity<ApiResponse<InvitationPreviewResponse>> preview(
            @RequestParam String token) {

        return ResponseEntity.ok(ApiResponse.ok(invitationService.previewInvitation(token)));
    }
}
