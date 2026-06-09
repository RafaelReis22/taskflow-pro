package com.taskflowpro.apikey.application.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ApiKeyCreatedResponse(
    UUID id,
    String name,
    String key,
    String keyPrefix,
    String[] scopes,
    Instant expiresAt,
    Instant createdAt
) {}
