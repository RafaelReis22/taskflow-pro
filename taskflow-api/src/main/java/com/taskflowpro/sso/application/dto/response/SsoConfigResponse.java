package com.taskflowpro.sso.application.dto.response;

import com.taskflowpro.sso.domain.entity.SsoConfig;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record SsoConfigResponse(
    UUID id,
    UUID organizationId,
    SsoConfig.SsoProtocol protocol,
    boolean enabled,
    String clientId,
    String issuerUrl,
    String idpMetadataUrl,
    String idpEntityId,
    String idpSsoUrl,
    String spEntityId,
    Map<String, Object> attributeMapping,
    Instant updatedAt,
    String emailDomain
) {
    public static SsoConfigResponse from(SsoConfig cfg) {
        return new SsoConfigResponse(
            cfg.getId(), cfg.getOrganizationId(), cfg.getProtocol(), cfg.isEnabled(),
            cfg.getClientId(), cfg.getIssuerUrl(), cfg.getIdpMetadataUrl(),
            cfg.getIdpEntityId(), cfg.getIdpSsoUrl(), cfg.getSpEntityId(),
            cfg.getAttributeMapping(), cfg.getUpdatedAt(), cfg.getEmailDomain());
    }
}
