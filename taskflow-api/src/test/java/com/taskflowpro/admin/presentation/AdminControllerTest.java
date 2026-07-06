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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AdminController")
class AdminControllerTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private OrganizationRepositoryPort organizationRepository;

    @Mock
    private OrganizationMemberRepositoryPort organizationMemberRepository;

    @Mock
    private UserRepositoryPort userRepository;

    private AdminController adminController;

    @BeforeEach
    void setUp() {
        adminController = new AdminController(
            subscriptionRepository, organizationRepository, organizationMemberRepository, userRepository);
    }

    private Subscription subscription(UUID orgId, PlanTier plan, SubscriptionStatus status) {
        return Subscription.builder().id(UUID.randomUUID()).organizationId(orgId)
            .plan(plan).status(status).build();
    }

    @Nested
    @DisplayName("metrics")
    class Metrics {

        @Test
        @DisplayName("calcula MRR estimado somando apenas assinaturas ativas de planos pagos")
        void deveCalcularMrrDeAssinaturasAtivas() {
            List<Subscription> subs = List.of(
                subscription(UUID.randomUUID(), PlanTier.PRO, SubscriptionStatus.ACTIVE),
                subscription(UUID.randomUUID(), PlanTier.BUSINESS, SubscriptionStatus.ACTIVE),
                subscription(UUID.randomUUID(), PlanTier.PRO, SubscriptionStatus.CANCELED),
                subscription(UUID.randomUUID(), PlanTier.FREE, SubscriptionStatus.ACTIVE)
            );
            when(subscriptionRepository.findAll()).thenReturn(subs);
            when(userRepository.count()).thenReturn(42L);

            ResponseEntity<ApiResponse<Map<String, Object>>> response = adminController.metrics();

            Map<String, Object> data = response.getBody().getData();
            assertThat(data.get("estimatedMrr")).isEqualTo(49.0 + 149.0);
            assertThat(data.get("totalUsers")).isEqualTo(42L);
            assertThat(data.get("totalOrganizations")).isEqualTo(4);
        }

        @Test
        @DisplayName("conta organizações em trial e distribuição por plano")
        void deveContarTrialEDistribuicaoDePlanos() {
            List<Subscription> subs = List.of(
                subscription(UUID.randomUUID(), PlanTier.FREE, SubscriptionStatus.TRIALING),
                subscription(UUID.randomUUID(), PlanTier.PRO, SubscriptionStatus.TRIALING),
                subscription(UUID.randomUUID(), PlanTier.BUSINESS, SubscriptionStatus.PAST_DUE),
                subscription(UUID.randomUUID(), PlanTier.FREE, SubscriptionStatus.ACTIVE)
            );
            when(subscriptionRepository.findAll()).thenReturn(subs);
            when(userRepository.count()).thenReturn(10L);

            ResponseEntity<ApiResponse<Map<String, Object>>> response = adminController.metrics();

            Map<String, Object> data = response.getBody().getData();
            assertThat(data.get("orgsOnTrial")).isEqualTo(2L);
            @SuppressWarnings("unchecked")
            Map<String, Long> planDistribution = (Map<String, Long>) data.get("planDistribution");
            assertThat(planDistribution.get("FREE")).isEqualTo(2L);
            assertThat(planDistribution.get("PRO")).isEqualTo(1L);
            assertThat(planDistribution.get("BUSINESS")).isEqualTo(1L);
            assertThat(planDistribution.get("PAST_DUE")).isEqualTo(1L);
        }

        @Test
        @DisplayName("retorna MRR zero quando não há assinaturas")
        void deveRetornarMrrZeroSemAssinaturas() {
            when(subscriptionRepository.findAll()).thenReturn(List.of());
            when(userRepository.count()).thenReturn(0L);

            ResponseEntity<ApiResponse<Map<String, Object>>> response = adminController.metrics();

            Map<String, Object> data = response.getBody().getData();
            assertThat(data.get("estimatedMrr")).isEqualTo(0.0);
            assertThat(data.get("totalOrganizations")).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("organizations")
    class Organizations {

        @Test
        @DisplayName("lista organizações ordenadas por data de criação decrescente")
        void deveListarOrganizacoesOrdenadasPorCriacao() {
            UUID org1Id = UUID.randomUUID();
            UUID org2Id = UUID.randomUUID();
            Subscription sub1 = subscription(org1Id, PlanTier.PRO, SubscriptionStatus.ACTIVE);
            Subscription sub2 = subscription(org2Id, PlanTier.FREE, SubscriptionStatus.ACTIVE);

            Organization org1 = Organization.builder().id(org1Id).name("Org Antiga")
                .createdAt(Instant.parse("2026-01-01T00:00:00Z")).build();
            Organization org2 = Organization.builder().id(org2Id).name("Org Nova")
                .createdAt(Instant.parse("2026-06-01T00:00:00Z")).build();

            when(subscriptionRepository.findAll()).thenReturn(List.of(sub1, sub2));
            when(organizationRepository.findById(org1Id)).thenReturn(Optional.of(org1));
            when(organizationRepository.findById(org2Id)).thenReturn(Optional.of(org2));
            when(organizationMemberRepository.countByOrganizationId(org1Id)).thenReturn(3);
            when(organizationMemberRepository.countByOrganizationId(org2Id)).thenReturn(1);

            ResponseEntity<ApiResponse<List<Map<String, Object>>>> response = adminController.organizations();

            List<Map<String, Object>> data = response.getBody().getData();
            assertThat(data).hasSize(2);
            assertThat(data.get(0).get("name")).isEqualTo("Org Nova");
            assertThat(data.get(1).get("name")).isEqualTo("Org Antiga");
            assertThat(data.get(0).get("memberCount")).isEqualTo(1);
        }

        @Test
        @DisplayName("ignora assinaturas cuja organização não existe mais")
        void deveIgnorarAssinaturasSemOrganizacao() {
            UUID orgId = UUID.randomUUID();
            Subscription sub = subscription(orgId, PlanTier.PRO, SubscriptionStatus.ACTIVE);

            when(subscriptionRepository.findAll()).thenReturn(List.of(sub));
            when(organizationRepository.findById(orgId)).thenReturn(Optional.empty());

            ResponseEntity<ApiResponse<List<Map<String, Object>>>> response = adminController.organizations();

            assertThat(response.getBody().getData()).isEmpty();
        }
    }
}
