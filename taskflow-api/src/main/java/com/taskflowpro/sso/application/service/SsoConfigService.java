package com.taskflowpro.sso.application.service;

import com.taskflowpro.sso.application.dto.request.SsoConfigRequest;
import com.taskflowpro.sso.application.dto.response.SsoConfigResponse;
import com.taskflowpro.sso.application.port.out.SsoConfigRepositoryPort;
import com.taskflowpro.sso.domain.entity.SsoConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SsoConfigService {

    private final SsoConfigRepositoryPort ssoConfigRepository;

    @Transactional(readOnly = true)
    public SsoConfigResponse get(UUID organizationId) {
        return ssoConfigRepository.findByOrganizationId(organizationId)
            .map(SsoConfigResponse::from)
            .orElse(null);
    }

    @Transactional
    public SsoConfigResponse upsert(UUID organizationId, SsoConfigRequest req) {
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

        return SsoConfigResponse.from(ssoConfigRepository.save(cfg));
    }
}
