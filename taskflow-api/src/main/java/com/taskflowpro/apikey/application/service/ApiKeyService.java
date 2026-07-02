package com.taskflowpro.apikey.application.service;

import com.taskflowpro.apikey.application.dto.response.ApiKeyCreatedResponse;
import com.taskflowpro.apikey.application.dto.response.ApiKeyResponse;
import com.taskflowpro.apikey.application.port.out.ApiKeyRepositoryPort;
import com.taskflowpro.apikey.domain.entity.ApiKey;
import com.taskflowpro.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private static final String KEY_PREFIX_VALUE = "tfp_";
    private static final int KEY_BYTES = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ApiKeyRepositoryPort apiKeyRepository;

    @Transactional
    public ApiKeyCreatedResponse create(
            UUID organizationId, UUID userId, String name, String[] scopes, Integer expiresInDays) {
        String rawKey = generateKey();
        String keyHash = sha256(rawKey);
        String prefix = rawKey.substring(0, Math.min(rawKey.length(), KEY_PREFIX_VALUE.length() + 6));

        Instant expiresAt = expiresInDays != null
            ? Instant.now().plus(expiresInDays, ChronoUnit.DAYS)
            : null;

        ApiKey saved = apiKeyRepository.save(ApiKey.builder()
            .organizationId(organizationId)
            .userId(userId)
            .name(name)
            .keyHash(keyHash)
            .keyPrefix(prefix)
            .scopes(scopes != null ? scopes : new String[]{})
            .expiresAt(expiresAt)
            .build());

        // saved.getCreatedAt() ainda não está preenchido aqui — @CreationTimestamp
        // só é aplicado por Hibernate no flush/commit da transação, que ainda não
        // aconteceu neste ponto do método. Sem isso, o frontend recebia
        // createdAt=null e mostrava "Invalid Date" na chave recém-criada.
        return new ApiKeyCreatedResponse(
            saved.getId(), saved.getName(), rawKey, prefix,
            saved.getScopes(), saved.getExpiresAt(), Instant.now());
    }

    @Transactional(readOnly = true)
    public List<ApiKeyResponse> list(UUID organizationId) {
        return apiKeyRepository.findByOrganizationId(organizationId)
            .stream()
            .map(ApiKeyResponse::from)
            .toList();
    }

    @Transactional
    public void revoke(UUID id, UUID organizationId) {
        ApiKey key = apiKeyRepository.findByIdAndOrganizationId(id, organizationId)
            .orElseThrow(() -> new BusinessException("API key não encontrada", HttpStatus.NOT_FOUND));
        key.setRevokedAt(Instant.now());
        apiKeyRepository.save(key);
    }

    public ApiKey authenticate(String rawKey) {
        String hash = sha256(rawKey);
        return apiKeyRepository.findByKeyHash(hash)
            .filter(ApiKey::isActive)
            .orElse(null);
    }

    public void recordUsage(ApiKey key) {
        key.setLastUsedAt(Instant.now());
        apiKeyRepository.save(key);
    }

    private String generateKey() {
        byte[] bytes = new byte[KEY_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return KEY_PREFIX_VALUE + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 não disponível", e);
        }
    }
}
