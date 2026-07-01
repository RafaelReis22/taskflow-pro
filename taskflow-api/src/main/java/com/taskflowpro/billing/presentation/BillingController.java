package com.taskflowpro.billing.presentation;

import com.taskflowpro.billing.application.dto.response.CheckoutResponse;
import com.taskflowpro.billing.application.dto.response.SubscriptionResponse;
import com.taskflowpro.billing.application.service.BillingService;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/billing")
@RequiredArgsConstructor
@Tag(name = "Billing", description = "Gerenciamento de assinaturas e pagamentos")
@SecurityRequirement(name = "bearerAuth")
public class BillingController {

    private final BillingService billingService;
    private final UserRepositoryPort userRepository;
    private final OrganizationRepositoryPort organizationRepository;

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

    @PostMapping("/cancel/{organizationId}")
    @Operation(summary = "Agenda cancelamento da assinatura para o fim do período atual (downgrade pro Gratuito)")
    public ResponseEntity<ApiResponse<SubscriptionResponse>> cancelarAssinatura(
            @PathVariable UUID organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(billingService.cancelarAssinatura(organizationId)));
    }

    @PostMapping("/portal/{organizationId}")
    @Operation(summary = "Abre portal de gerenciamento de cobrança Stripe")
    public ResponseEntity<ApiResponse<CheckoutResponse>> abrirPortal(
            @PathVariable UUID organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(billingService.abrirPortal(organizationId)));
    }

    // Path, verbo e nomes de campo abaixo são os que o formulário de
    // "Dados fiscais" em /dashboard/billing realmente envia — o endpoint
    // antigo (PUT /fiscal, campos cnpj/billingName/billingEmail/ie) nunca
    // batia com o que o frontend chamava (POST /tax-info, campos
    // cpfCnpj/razaoSocial/emailCobranca/endereco), então salvar dados
    // fiscais sempre falhava com 404 silenciosamente.
    @PostMapping("/tax-info/{organizationId}")
    @Operation(summary = "Atualiza dados fiscais (CPF/CNPJ) da organização para faturamento")
    public ResponseEntity<ApiResponse<Void>> atualizarDadosFiscais(
            @PathVariable UUID organizationId,
            @RequestBody Map<String, String> body) {
        String cpfCnpj = body.get("cpfCnpj");
        if (cpfCnpj != null && !cpfCnpj.matches("\\d{11}|\\d{14}")) {
            throw new BusinessException("CPF ou CNPJ inválido — envie apenas os dígitos (11 ou 14)",
                    HttpStatus.BAD_REQUEST);
        }

        organizationRepository.findById(organizationId)
            .ifPresent(org -> {
                org.setCnpj(cpfCnpj);
                org.setBillingName(body.get("razaoSocial"));
                org.setBillingEmail(body.get("emailCobranca"));
                org.setBillingAddress(Map.of("formatted", body.getOrDefault("endereco", "")));
                organizationRepository.save(org);
            });

        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
