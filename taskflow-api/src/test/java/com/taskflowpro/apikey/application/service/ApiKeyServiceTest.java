package com.taskflowpro.apikey.application.service;

import com.taskflowpro.apikey.application.dto.response.ApiKeyCreatedResponse;
import com.taskflowpro.apikey.application.dto.response.ApiKeyResponse;
import com.taskflowpro.apikey.application.port.out.ApiKeyRepositoryPort;
import com.taskflowpro.apikey.domain.entity.ApiKey;
import com.taskflowpro.shared.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ApiKeyService")
class ApiKeyServiceTest {

    @Mock
    private ApiKeyRepositoryPort apiKeyRepository;

    @InjectMocks
    private ApiKeyService apiKeyService;

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("deve criar chave com prefixo e hash")
        void deveCriarChaveComPrefixoEHash() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            when(apiKeyRepository.save(any())).thenAnswer(inv -> {
                ApiKey k = inv.getArgument(0);
                k.setId(UUID.randomUUID());
                k.setCreatedAt(Instant.now());
                return k;
            });

            ApiKeyCreatedResponse resp = apiKeyService.create(orgId, userId, "CI Key", null, null);

            assertThat(resp.key()).startsWith("tfp_");
            assertThat(resp.keyPrefix()).startsWith("tfp_");
            assertThat(resp.name()).isEqualTo("CI Key");
            verify(apiKeyRepository).save(any(ApiKey.class));
        }

        @Test
        @DisplayName("deve criar chave com expiração")
        void deveCriarChaveComExpiracao() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            when(apiKeyRepository.save(any())).thenAnswer(inv -> {
                ApiKey k = inv.getArgument(0);
                k.setId(UUID.randomUUID());
                k.setCreatedAt(Instant.now());
                return k;
            });

            ApiKeyCreatedResponse resp = apiKeyService.create(orgId, userId, "Temp Key", null, 30);

            assertThat(resp.expiresAt()).isNotNull();
            assertThat(resp.expiresAt()).isAfter(Instant.now());
        }
    }

    @Nested
    @DisplayName("list")
    class ListKeys {

        @Test
        @DisplayName("deve listar chaves da organização")
        void deveListarChaves() {
            UUID orgId = UUID.randomUUID();
            ApiKey key = ApiKey.builder()
                .id(UUID.randomUUID())
                .organizationId(orgId)
                .name("Key 1")
                .keyPrefix("tfp_ab")
                .keyHash("hash1")
                .scopes(new String[]{"read"})
                .build();

            when(apiKeyRepository.findByOrganizationId(orgId)).thenReturn(List.of(key));

            List<ApiKeyResponse> result = apiKeyService.list(orgId);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).name()).isEqualTo("Key 1");
        }
    }

    @Nested
    @DisplayName("revoke")
    class Revoke {

        @Test
        @DisplayName("deve revogar chave existente")
        void deveRevogarChave() {
            UUID orgId = UUID.randomUUID();
            UUID keyId = UUID.randomUUID();
            ApiKey key = ApiKey.builder()
                .id(keyId)
                .organizationId(orgId)
                .name("Key")
                .keyHash("hash")
                .keyPrefix("tfp_ab")
                .scopes(new String[]{})
                .build();

            when(apiKeyRepository.findByIdAndOrganizationId(keyId, orgId)).thenReturn(Optional.of(key));
            when(apiKeyRepository.save(any())).thenReturn(key);

            apiKeyService.revoke(keyId, orgId);

            assertThat(key.getRevokedAt()).isNotNull();
            verify(apiKeyRepository).save(key);
        }

        @Test
        @DisplayName("deve lançar exceção para chave inexistente")
        void deveLancarExcecaoParaChaveInexistente() {
            UUID orgId = UUID.randomUUID();
            UUID keyId = UUID.randomUUID();

            when(apiKeyRepository.findByIdAndOrganizationId(keyId, orgId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> apiKeyService.revoke(keyId, orgId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("API key não encontrada");
        }
    }

    @Nested
    @DisplayName("authenticate")
    class Authenticate {

        @Test
        @DisplayName("deve autenticar chave válida")
        void deveAutenticarChaveValida() {
            String rawKey = "tfp_testvalidkey12345";
            ApiKey key = ApiKey.builder()
                .id(UUID.randomUUID())
                .name("Valid Key")
                .keyPrefix("tfp_te")
                .scopes(new String[]{})
                .build();

            when(apiKeyRepository.findByKeyHash(any())).thenReturn(Optional.of(key));

            ApiKey result = apiKeyService.authenticate(rawKey);

            assertThat(result).isNotNull();
            assertThat(result.getName()).isEqualTo("Valid Key");
        }

        @Test
        @DisplayName("deve retornar null para chave inválida")
        void deveRetornarNullParaChaveInvalida() {
            when(apiKeyRepository.findByKeyHash(any())).thenReturn(Optional.empty());

            ApiKey result = apiKeyService.authenticate("invalid_key");

            assertThat(result).isNull();
        }

        @Test
        @DisplayName("deve retornar null para chave revogada")
        void deveRetornarNullParaChaveRevogada() {
            ApiKey revoked = ApiKey.builder()
                .id(UUID.randomUUID())
                .name("Revoked")
                .keyPrefix("tfp_re")
                .scopes(new String[]{})
                .revokedAt(Instant.now())
                .build();

            when(apiKeyRepository.findByKeyHash(any())).thenReturn(Optional.of(revoked));

            ApiKey result = apiKeyService.authenticate("tfp_revokedkey");

            assertThat(result).isNull();
        }
    }
}
