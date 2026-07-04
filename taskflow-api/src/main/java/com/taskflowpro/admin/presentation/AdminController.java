package com.taskflowpro.admin.presentation;

import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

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
    private final OrganizationMemberRepositoryPort organizationMemberRepository;
    private final UserRepositoryPort userRepository;

    @GetMapping("/metrics")
    @Operation(summary = "Métricas gerais da plataforma")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> metrics() {
        List<Subscription> subs = subscriptionRepository.findAll();

        double mrr = subs.stream()
            .filter(s -> s.getStatus() == SubscriptionStatus.ACTIVE)
            .mapToDouble(s -> switch (s.getPlan()) {
                case PRO -> PRO_MRR;
                case BUSINESS -> BUSINESS_MRR;
                default -> 0.0;
            })
            .sum();

        long orgsOnTrial = subs.stream()
            .filter(s -> s.getStatus() == SubscriptionStatus.TRIALING)
            .count();

        Map<String, Long> planDistribution = Map.of(
            "FREE", subs.stream().filter(s -> s.getPlan() == PlanTier.FREE).count(),
            "PRO", subs.stream().filter(s -> s.getPlan() == PlanTier.PRO).count(),
            "BUSINESS", subs.stream().filter(s -> s.getPlan() == PlanTier.BUSINESS).count(),
            "PAST_DUE", subs.stream().filter(s -> s.getStatus() == SubscriptionStatus.PAST_DUE).count()
        );

        Map<String, Object> result = Map.of(
            "totalUsers", userRepository.count(),
            "totalOrganizations", subs.size(),
            "estimatedMrr", mrr,
            "orgsOnTrial", orgsOnTrial,
            "planDistribution", planDistribution
        );

        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/organizations")
    @Operation(summary = "Lista organizações com plano, status e contagem de membros")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> organizations() {
        List<Subscription> subs = subscriptionRepository.findAll();

        List<Map<String, Object>> result = subs.stream()
            .map(sub -> {
                Organization org = organizationRepository.findById(sub.getOrganizationId()).orElse(null);
                if (org == null) {
                    return null;
                }
                int memberCount = organizationMemberRepository.countByOrganizationId(org.getId());
                Instant createdAt = org.getCreatedAt();
                return Map.<String, Object>of(
                    "id", org.getId(),
                    "name", org.getName(),
                    "plan", sub.getPlan().name(),
                    "status", sub.getStatus().name(),
                    "memberCount", memberCount,
                    "createdAt", createdAt
                );
            })
            .filter(m -> m != null)
            .sorted(Comparator.comparing((Map<String, Object> m) -> (Instant) m.get("createdAt")).reversed())
            .toList();

        return ResponseEntity.ok(ApiResponse.ok(result));
    }
}
