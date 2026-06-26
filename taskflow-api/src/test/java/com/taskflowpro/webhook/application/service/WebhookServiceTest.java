package com.taskflowpro.webhook.application.service;

import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.webhook.application.dto.request.CreateWebhookRequest;
import com.taskflowpro.webhook.application.dto.request.UpdateWebhookRequest;
import com.taskflowpro.webhook.application.dto.response.WebhookResponse;
import com.taskflowpro.webhook.application.port.out.WebhookDeliveryRepositoryPort;
import com.taskflowpro.webhook.application.port.out.WebhookRepositoryPort;
import com.taskflowpro.webhook.domain.entity.Webhook;
import com.taskflowpro.webhook.domain.enums.WebhookEventType;
import com.taskflowpro.webhook.domain.enums.WebhookStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("WebhookService")
class WebhookServiceTest {

    @Mock WebhookRepositoryPort webhookRepository;
    @Mock WebhookDeliveryRepositoryPort deliveryRepository;
    @Mock OrganizationRepositoryPort organizationRepository;
    @Mock OrganizationMemberRepositoryPort orgMemberRepository;
    @Mock SubscriptionRepository subscriptionRepository;

    private WebhookService service;

    @BeforeEach
    void setUp() {
        service = new WebhookService(
            webhookRepository, deliveryRepository, organizationRepository, orgMemberRepository,
            subscriptionRepository);
    }

    @Nested
    @DisplayName("create()")
    class Create {

        @Test
        @DisplayName("deve criar webhook quando requisitante é ADMIN")
        void deveCriarWebhookParaAdmin() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            Organization org = org(orgId);
            OrganizationMember admin = member(orgId, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(subscriptionRepository.findByOrganizationId(orgId))
                .thenReturn(Optional.of(Subscription.builder()
                    .organizationId(orgId)
                    .plan(PlanTier.PRO)
                    .status(SubscriptionStatus.ACTIVE)
                    .build()));
            when(webhookRepository.save(any())).thenAnswer(inv -> {
                Webhook w = inv.getArgument(0);
                w.setId(UUID.randomUUID());
                w.setCreatedAt(Instant.now());
                w.setUpdatedAt(Instant.now());
                return w;
            });

            CreateWebhookRequest request = new CreateWebhookRequest(
                "Meu Webhook", "https://example.com/hook",
                List.of(WebhookEventType.TASK_CREATED, WebhookEventType.COMMENT_ADDED), null);

            WebhookResponse response = service.create(orgId, request, adminId);

            assertThat(response.name()).isEqualTo("Meu Webhook");
            assertThat(response.events()).containsExactlyInAnyOrder(
                WebhookEventType.TASK_CREATED.name(), WebhookEventType.COMMENT_ADDED.name());
        }

        @Test
        @DisplayName("deve lançar exceção quando organização está no plano Free")
        void deveLancarExcecaoQuandoPlanoFree() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            Organization org = org(orgId);
            OrganizationMember admin = member(orgId, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());

            CreateWebhookRequest request = new CreateWebhookRequest(
                "Meu Webhook", "https://example.com/hook",
                List.of(WebhookEventType.TASK_CREATED), null);

            assertThatThrownBy(() -> service.create(orgId, request, adminId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Pro");
        }

        @Test
        @DisplayName("deve lançar exceção quando requisitante é MEMBER")
        void deveLancarExcecaoParaMember() {
            UUID orgId = UUID.randomUUID();
            UUID memberId = UUID.randomUUID();
            Organization org = org(orgId);
            OrganizationMember member = member(orgId, memberId, OrganizationMemberRole.MEMBER);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.findByOrganizationIdAndUserId(orgId, memberId))
                .thenReturn(Optional.of(member));

            CreateWebhookRequest request = new CreateWebhookRequest(
                "Webhook", "https://example.com/hook",
                List.of(WebhookEventType.TASK_CREATED), null);

            assertThatThrownBy(() -> service.create(orgId, request, memberId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("OWNER ou ADMIN");
        }
    }

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("deve excluir webhook quando requisitante é OWNER")
        void deveExcluirWebhook() {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            UUID webhookId = UUID.randomUUID();
            Organization org = org(orgId);
            OrganizationMember owner = member(orgId, ownerId, OrganizationMemberRole.OWNER);
            Webhook webhook = webhook(webhookId, orgId);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.findByOrganizationIdAndUserId(orgId, ownerId))
                .thenReturn(Optional.of(owner));
            when(webhookRepository.findByIdAndOrganizationId(webhookId, orgId))
                .thenReturn(Optional.of(webhook));

            service.delete(orgId, webhookId, ownerId);

            verify(webhookRepository).delete(webhookId);
        }

        @Test
        @DisplayName("deve lançar exceção quando webhook não é encontrado")
        void deveLancarExcecaoWebhookNaoEncontrado() {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            UUID webhookId = UUID.randomUUID();
            Organization org = org(orgId);
            OrganizationMember owner = member(orgId, ownerId, OrganizationMemberRole.OWNER);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.findByOrganizationIdAndUserId(orgId, ownerId))
                .thenReturn(Optional.of(owner));
            when(webhookRepository.findByIdAndOrganizationId(webhookId, orgId))
                .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(orgId, webhookId, ownerId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("update()")
    class Update {

        @Test
        @DisplayName("deve atualizar status para DISABLED")
        void deveAtualizarStatus() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID webhookId = UUID.randomUUID();
            Organization org = org(orgId);
            OrganizationMember admin = member(orgId, adminId, OrganizationMemberRole.ADMIN);
            Webhook webhook = webhook(webhookId, orgId);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(webhookRepository.findByIdAndOrganizationId(webhookId, orgId))
                .thenReturn(Optional.of(webhook));
            when(webhookRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateWebhookRequest request = new UpdateWebhookRequest(
                null, null, null, WebhookStatus.DISABLED);

            WebhookResponse response = service.update(orgId, webhookId, request, adminId);

            assertThat(response.status()).isEqualTo(WebhookStatus.DISABLED);
        }
    }

    private Organization org(UUID orgId) {
        return Organization.builder()
            .id(orgId)
            .name("Org Teste")
            .slug("org-teste")
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
    }

    private OrganizationMember member(UUID orgId, UUID userId, OrganizationMemberRole role) {
        User user = User.builder()
            .id(userId).firstName("User").lastName("Teste")
            .email("user@test.com").emailNormalized("user@test.com")
            .passwordHash("hash").status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now()).build();
        Organization organization = org(orgId);
        return OrganizationMember.builder()
            .id(UUID.randomUUID())
            .organization(organization)
            .user(user)
            .role(role)
            .joinedAt(Instant.now())
            .build();
    }

    private Webhook webhook(UUID id, UUID orgId) {
        Webhook w = new Webhook();
        w.setId(id);
        w.setOrganizationId(orgId);
        w.setName("Webhook Teste");
        w.setUrl("https://example.com/hook");
        w.setSecret("secret123");
        w.setStatus(WebhookStatus.ACTIVE);
        w.setEvents("TASK_CREATED");
        w.setCreatedAt(Instant.now());
        w.setUpdatedAt(Instant.now());
        return w;
    }
}
