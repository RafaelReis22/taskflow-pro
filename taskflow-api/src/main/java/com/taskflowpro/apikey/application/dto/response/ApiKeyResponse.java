package com.taskflowpro.apikey.application.dto.response;

import com.taskflowpro.apikey.domain.entity.ApiKey;

import java.time.Instant;
import java.util.UUID;

public record ApiKeyResponse(
    UUID id,
    String name,
    String keyPrefix,
    String[] scopes,
    Instant lastUsedAt,
    Instant expiresAt,
    Instant createdAt,
    boolean active
) {
    public static ApiKeyResponse from(ApiKey key) {
        return new ApiKeyResponse(
            key.getId(),
            key.getName(),
            key.getKeyPrefix(),
            key.getScopes(),
            key.getLastUsedAt(),
            key.getExpiresAt(),
            key.getCreatedAt(),
            key.isActive()
        );
    }
}
