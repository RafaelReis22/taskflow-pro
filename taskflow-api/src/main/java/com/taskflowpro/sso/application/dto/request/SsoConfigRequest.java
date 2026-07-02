package com.taskflowpro.sso.application.dto.request;

import com.taskflowpro.sso.domain.entity.SsoConfig;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record SsoConfigRequest(
    @NotNull SsoConfig.SsoProtocol protocol,
    boolean enabled,
    String clientId,
    String clientSecret,
    String issuerUrl,
    String idpMetadataUrl,
    String idpEntityId,
    String idpSsoUrl,
    String spEntityId,
    Map<String, Object> attributeMapping,
    String emailDomain
) {}
