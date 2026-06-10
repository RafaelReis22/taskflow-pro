package com.taskflowpro.sso.application.port.out;

import com.taskflowpro.sso.domain.entity.SsoConfig;

import java.util.Optional;
import java.util.UUID;

public interface SsoConfigRepositoryPort {

    SsoConfig save(SsoConfig ssoConfig);

    Optional<SsoConfig> findByOrganizationId(UUID organizationId);
}
