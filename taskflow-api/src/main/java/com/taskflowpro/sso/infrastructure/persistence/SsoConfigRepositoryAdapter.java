package com.taskflowpro.sso.infrastructure.persistence;

import com.taskflowpro.sso.application.port.out.SsoConfigRepositoryPort;
import com.taskflowpro.sso.domain.entity.SsoConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SsoConfigRepositoryAdapter implements SsoConfigRepositoryPort {

    private final SsoConfigJpaRepository jpa;

    @Override
    public SsoConfig save(SsoConfig ssoConfig) {
        return jpa.save(ssoConfig);
    }

    @Override
    public Optional<SsoConfig> findByOrganizationId(UUID organizationId) {
        return jpa.findByOrganizationId(organizationId);
    }
}
