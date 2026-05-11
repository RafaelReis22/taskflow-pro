package com.taskflowpro.billing.infrastructure.rest;

import com.taskflowpro.billing.application.dto.response.CheckoutResponse;
import com.taskflowpro.billing.application.dto.response.SubscriptionResponse;
import com.taskflowpro.billing.application.service.BillingService;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/billing")
@RequiredArgsConstructor
@Tag(name = "Billing", description = "Gerenciamento de assinaturas e pagamentos")
@SecurityRequirement(name = "bearerAuth")
public class BillingController {

    private final BillingService billingService;
    private final UserRepositoryPort userRepository;

    @GetMapping("/subscription/{organizationId}")
    @Operation(summary = "Retorna assinatura atual da organização")
    public ResponseEntity<ApiResponse<SubscriptionResponse>> buscarAssinatura(
            @PathVariable UUID organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(billingService.buscarAssinatura(organizationId)));
    }

    @PostMapping("/checkout/{organizationId}")
    @Operation(summary = "Cria sessão de checkout Stripe")
    public ResponseEntity<ApiResponse<CheckoutResponse>> criarCheckout(
            @PathVariable UUID organizationId,
            @RequestParam PlanTier plano,
            @AuthenticationPrincipal String userId) {
        String email = userRepository.findById(UUID.fromString(userId))
                .map(u -> u.getEmail())
                .orElseThrow(() -> new BusinessException("Usuário não encontrado", HttpStatus.NOT_FOUND));
        return ResponseEntity.ok(ApiResponse.ok(
                billingService.criarCheckout(organizationId, email, plano)));
    }

    @PostMapping("/portal/{organizationId}")
    @Operation(summary = "Abre portal de gerenciamento de cobrança Stripe")
    public ResponseEntity<ApiResponse<CheckoutResponse>> abrirPortal(
            @PathVariable UUID organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(billingService.abrirPortal(organizationId)));
    }
}
