package com.taskflowpro.sso.application.service;

import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.sso.application.dto.request.SsoConfigRequest;
import com.taskflowpro.sso.application.dto.response.SsoConfigResponse;
import com.taskflowpro.sso.application.port.out.SsoConfigRepositoryPort;
import com.taskflowpro.sso.domain.entity.SsoConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SsoConfigService {

    private final SsoConfigRepositoryPort ssoConfigRepository;
    private final OrganizationMemberRepositoryPort memberRepository;

    @Transactional(readOnly = true)
    public SsoConfigResponse get(UUID organizationId, UUID requesterId) {
        assertOwner(organizationId, requesterId);
        return ssoConfigRepository.findByOrganizationId(organizationId)
            .map(SsoConfigResponse::from)
            .orElse(null);
    }

    @Transactional
    public SsoConfigResponse upsert(UUID organizationId, UUID requesterId, SsoConfigRequest req) {
        assertOwner(organizationId, requesterId);
        SsoConfig cfg = ssoConfigRepository.findByOrganizationId(organizationId)
            .orElseGet(() -> SsoConfig.builder().organizationId(organizationId).build());

        cfg.setProtocol(req.protocol());
        cfg.setEnabled(req.enabled());
        cfg.setClientId(req.clientId());
        cfg.setClientSecret(req.clientSecret());
        cfg.setIssuerUrl(req.issuerUrl());
        cfg.setIdpMetadataUrl(req.idpMetadataUrl());
        cfg.setIdpEntityId(req.idpEntityId());
        cfg.setIdpSsoUrl(req.idpSsoUrl());
        cfg.setSpEntityId(req.spEntityId());
        cfg.setAttributeMapping(req.attributeMapping() != null ? req.attributeMapping() : Map.of());
        cfg.setEmailDomain(req.emailDomain());

        return SsoConfigResponse.from(ssoConfigRepository.save(cfg));
    }

    // O @PreAuthorize("hasRole('ADMIN') or hasRole('OWNER')") que existia
    // antes nesses endpoints nunca funcionou — User.getRole() sempre
    // retorna "ROLE_USER" fixo, não existe papel de organização como
    // GrantedAuthority do Spring Security nesse sistema. Isso tornava a
    // configuração de SSO inacessível pra qualquer usuário, incluindo o
    // owner de verdade. Checagem correta é via papel de membro da
    // organização, mesmo padrão usado em InvitationService.
    private void assertOwner(UUID organizationId, UUID requesterId) {
        OrganizationMember membership = memberRepository
            .findByOrganizationIdAndUserId(organizationId, requesterId)
            .orElseThrow(() -> new BusinessException("Acesso negado", HttpStatus.FORBIDDEN));

        if (membership.getRole() != OrganizationMemberRole.OWNER) {
            throw new BusinessException(
                "Apenas o Owner da organização pode configurar SSO", HttpStatus.FORBIDDEN);
        }
    }
}
