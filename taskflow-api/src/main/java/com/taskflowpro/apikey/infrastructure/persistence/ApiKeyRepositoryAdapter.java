package com.taskflowpro.apikey.infrastructure.persistence;

import com.taskflowpro.apikey.application.port.out.ApiKeyRepositoryPort;
import com.taskflowpro.apikey.domain.entity.ApiKey;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ApiKeyRepositoryAdapter implements ApiKeyRepositoryPort {

    private final ApiKeyJpaRepository jpa;

    @Override
    public ApiKey save(ApiKey apiKey) {
        return jpa.save(apiKey);
    }

    @Override
    public Optional<ApiKey> findByKeyHash(String keyHash) {
        return jpa.findByKeyHash(keyHash);
    }

    @Override
    public List<ApiKey> findByOrganizationId(UUID organizationId) {
        return jpa.findByOrganizationId(organizationId);
    }

    @Override
    public Optional<ApiKey> findByIdAndOrganizationId(UUID id, UUID organizationId) {
        return jpa.findByIdAndOrganizationId(id, organizationId);
    }

    @Override
    public void delete(ApiKey apiKey) {
        jpa.delete(apiKey);
    }
}
