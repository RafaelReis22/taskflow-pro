package com.taskflowpro.admin.presentation;

import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.shared.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Painel administrativo da plataforma")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private static final double PRO_MRR = 49.0;
    private static final double BUSINESS_MRR = 149.0;

    private final SubscriptionRepository subscriptionRepository;
    private final OrganizationRepositoryPort organizationRepository;

    @GetMapping("/metrics")
    @Operation(summary = "Métricas gerais da plataforma")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> metrics() {
        List<Subscription> subs = subscriptionRepository.findAll();

        long totalOrgs = subs.size();
        Map<SubscriptionStatus, Long> byStatus = subs.stream()
            .collect(Collectors.groupingBy(Subscription::getStatus, Collectors.counting()));
        Map<PlanTier, Long> byPlan = subs.stream()
            .collect(Collectors.groupingBy(Subscription::getPlan, Collectors.counting()));

        double mrr = subs.stream()
            .filter(s -> s.getStatus() == SubscriptionStatus.ACTIVE)
            .mapToDouble(s -> switch (s.getPlan()) {
                case PRO -> PRO_MRR;
                case BUSINESS -> BUSINESS_MRR;
                default -> 0.0;
            })
            .sum();

        Map<String, Object> result = Map.of(
            "totalOrganizations", totalOrgs,
            "mrr", mrr,
            "subscriptionsByStatus", byStatus,
            "subscriptionsByPlan", byPlan
        );

        return ResponseEntity.ok(ApiResponse.ok(result));
    }
}
