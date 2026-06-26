package com.taskflowpro.webhook.application.service;

import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.webhook.application.dto.request.CreateWebhookRequest;
import com.taskflowpro.webhook.application.dto.request.UpdateWebhookRequest;
import com.taskflowpro.webhook.application.dto.response.WebhookDeliveryResponse;
import com.taskflowpro.webhook.application.dto.response.WebhookResponse;
import com.taskflowpro.webhook.application.port.out.WebhookDeliveryRepositoryPort;
import com.taskflowpro.webhook.application.port.out.WebhookRepositoryPort;
import com.taskflowpro.webhook.domain.entity.Webhook;
import com.taskflowpro.webhook.domain.enums.WebhookEventType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WebhookService {

    private static final int SECRET_BYTES = 32;

    private final WebhookRepositoryPort webhookRepository;
    private final WebhookDeliveryRepositoryPort deliveryRepository;
    private final OrganizationRepositoryPort organizationRepository;
    private final OrganizationMemberRepositoryPort orgMemberRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public WebhookResponse create(UUID orgId, CreateWebhookRequest request, UUID requesterId) {
        assertOrganizationAdmin(orgId, requesterId);
        assertPlanAllowsWebhooks(orgId);

        List<String> eventNames = request.events().stream()
            .map(WebhookEventType::name)
            .collect(Collectors.toList());

        Webhook webhook = Webhook.builder()
            .organizationId(orgId)
            .projectId(request.projectId())
            .name(request.name())
            .url(request.url())
            .secret(generateSecret())
            .createdBy(requesterId)
            .build();
        webhook.setEventList(eventNames);

        return WebhookResponse.from(webhookRepository.save(webhook));
    }

    @Transactional(readOnly = true)
    public List<WebhookResponse> list(UUID orgId, UUID requesterId) {
        assertOrganizationMember(orgId, requesterId);
        return webhookRepository.findAllByOrganizationId(orgId).stream()
            .map(WebhookResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public WebhookResponse findById(UUID orgId, UUID webhookId, UUID requesterId) {
        assertOrganizationMember(orgId, requesterId);
        return WebhookResponse.from(loadWebhook(webhookId, orgId));
    }

    @Transactional
    public WebhookResponse update(UUID orgId, UUID webhookId, UpdateWebhookRequest request, UUID requesterId) {
        assertOrganizationAdmin(orgId, requesterId);
        Webhook webhook = loadWebhook(webhookId, orgId);

        if (request.name() != null) {
            webhook.setName(request.name());
        }
        if (request.url() != null) {
            webhook.setUrl(request.url());
        }
        if (request.events() != null && !request.events().isEmpty()) {
            List<String> names = request.events().stream()
                .map(WebhookEventType::name)
                .collect(Collectors.toList());
            webhook.setEventList(names);
        }
        if (request.status() != null) {
            webhook.setStatus(request.status());
        }

        return WebhookResponse.from(webhookRepository.save(webhook));
    }

    @Transactional
    public void delete(UUID orgId, UUID webhookId, UUID requesterId) {
        assertOrganizationAdmin(orgId, requesterId);
        loadWebhook(webhookId, orgId);
        webhookRepository.delete(webhookId);
    }

    @Transactional(readOnly = true)
    public List<WebhookDeliveryResponse> listDeliveries(UUID orgId, UUID webhookId, UUID requesterId) {
        assertOrganizationMember(orgId, requesterId);
        loadWebhook(webhookId, orgId);
        return deliveryRepository.findAllByWebhookId(webhookId).stream()
            .map(WebhookDeliveryResponse::from)
            .toList();
    }

    private String generateSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private Webhook loadWebhook(UUID webhookId, UUID orgId) {
        return webhookRepository.findByIdAndOrganizationId(webhookId, orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Webhook não encontrado"));
    }

    private void assertOrganizationMember(UUID orgId, UUID userId) {
        Organization org = organizationRepository.findById(orgId)
            .filter(o -> !o.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Organização não encontrada"));
        if (!orgMemberRepository.existsByOrganizationIdAndUserId(org.getId(), userId)) {
            throw new BusinessException("Acesso negado à organização", HttpStatus.FORBIDDEN);
        }
    }

    private void assertPlanAllowsWebhooks(UUID orgId) {
        PlanTier plan = subscriptionRepository.findByOrganizationId(orgId)
            .map(sub -> sub.getPlan())
            .orElse(PlanTier.FREE);
        if (plan == PlanTier.FREE) {
            throw new BusinessException(
                "Webhooks personalizados são um recurso Pro. Faça upgrade para continuar.",
                HttpStatus.PAYMENT_REQUIRED);
        }
    }

    private void assertOrganizationAdmin(UUID orgId, UUID userId) {
        Organization org = organizationRepository.findById(orgId)
            .filter(o -> !o.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Organização não encontrada"));
        OrganizationMember member = orgMemberRepository
            .findByOrganizationIdAndUserId(org.getId(), userId)
            .orElseThrow(() -> new BusinessException("Acesso negado à organização", HttpStatus.FORBIDDEN));
        boolean isAdmin = member.getRole() == OrganizationMemberRole.OWNER
            || member.getRole() == OrganizationMemberRole.ADMIN;
        if (!isAdmin) {
            throw new BusinessException(
                "Apenas OWNER ou ADMIN podem gerenciar webhooks", HttpStatus.FORBIDDEN);
        }
    }
}
