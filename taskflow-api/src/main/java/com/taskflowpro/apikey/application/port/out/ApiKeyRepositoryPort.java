package com.taskflowpro.apikey.application.port.out;

import com.taskflowpro.apikey.domain.entity.ApiKey;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApiKeyRepositoryPort {

    ApiKey save(ApiKey apiKey);

    Optional<ApiKey> findByKeyHash(String keyHash);

    List<ApiKey> findByOrganizationId(UUID organizationId);

    Optional<ApiKey> findByIdAndOrganizationId(UUID id, UUID organizationId);

    void delete(ApiKey apiKey);
}
