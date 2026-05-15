package com.taskflowpro.user.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.user.application.dto.response.UserDataExportResponse;
import com.taskflowpro.user.application.service.UserPrivacyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
@Tag(name = "Privacidade", description = "Direitos LGPD — exportação e exclusão de dados pessoais")
@SecurityRequirement(name = "bearerAuth")
public class UserPrivacyController {

    private final UserPrivacyService userPrivacyService;

    @GetMapping("/data-export")
    @Operation(summary = "Exporta todos os dados pessoais do usuário autenticado (LGPD Art. 18)")
    public ResponseEntity<ApiResponse<UserDataExportResponse>> exportarDadosPessoais(
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(ApiResponse.ok(
                userPrivacyService.exportarDadosPessoais(UUID.fromString(userId))));
    }

    @DeleteMapping
    @Operation(summary = "Anonimiza a conta do usuário autenticado (LGPD Art. 18 — direito ao esquecimento)")
    public ResponseEntity<ApiResponse<Void>> anonimizarConta(
            @AuthenticationPrincipal String userId) {
        userPrivacyService.anonimizarConta(UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
