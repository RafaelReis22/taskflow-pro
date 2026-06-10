package com.taskflowpro.sso.infrastructure.persistence;

import com.taskflowpro.sso.domain.entity.SsoConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SsoConfigJpaRepository extends JpaRepository<SsoConfig, UUID> {

    Optional<SsoConfig> findByOrganizationId(UUID organizationId);
}
