package com.taskflowpro.sso.application.service;

import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.sso.application.dto.request.SsoConfigRequest;
import com.taskflowpro.sso.application.dto.response.SsoConfigResponse;
import com.taskflowpro.sso.application.port.out.SsoConfigRepositoryPort;
import com.taskflowpro.sso.domain.entity.SsoConfig;
import com.taskflowpro.sso.domain.entity.SsoConfig.SsoProtocol;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("SsoConfigService")
class SsoConfigServiceTest {

    @Mock
    private SsoConfigRepositoryPort ssoConfigRepository;

    @Mock
    private OrganizationMemberRepositoryPort memberRepository;

    @InjectMocks
    private SsoConfigService ssoConfigService;

    private void mockOwner(UUID orgId, UUID userId) {
        OrganizationMember membership = OrganizationMember.builder()
            .role(OrganizationMemberRole.OWNER)
            .build();
        when(memberRepository.findByOrganizationIdAndUserId(orgId, userId))
            .thenReturn(Optional.of(membership));
    }

    @Nested
    @DisplayName("get")
    class Get {

        @Test
        @DisplayName("deve retornar config existente")
        void deveRetornarConfigExistente() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            mockOwner(orgId, userId);
            SsoConfig cfg = SsoConfig.builder()
                .id(UUID.randomUUID())
                .organizationId(orgId)
                .protocol(SsoProtocol.OIDC)
                .enabled(true)
                .clientId("client-id")
                .issuerUrl("https://issuer.example.com")
                .attributeMapping(Map.of())
                .build();

            when(ssoConfigRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(cfg));

            SsoConfigResponse resp = ssoConfigService.get(orgId, userId);

            assertThat(resp).isNotNull();
            assertThat(resp.protocol()).isEqualTo(SsoProtocol.OIDC);
            assertThat(resp.enabled()).isTrue();
        }

        @Test
        @DisplayName("deve retornar null quando não existe config")
        void deveRetornarNullQuandoNaoExiste() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            mockOwner(orgId, userId);
            when(ssoConfigRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());

            SsoConfigResponse resp = ssoConfigService.get(orgId, userId);

            assertThat(resp).isNull();
        }

        @Test
        @DisplayName("deve negar acesso quando requisitante não é owner")
        void deveNegarAcessoQuandoNaoEhOwner() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            OrganizationMember membership = OrganizationMember.builder()
                .role(OrganizationMemberRole.ADMIN)
                .build();
            when(memberRepository.findByOrganizationIdAndUserId(orgId, userId))
                .thenReturn(Optional.of(membership));

            assertThatThrownBy(() -> ssoConfigService.get(orgId, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Owner");
        }
    }

    @Nested
    @DisplayName("upsert")
    class Upsert {

        @Test
        @DisplayName("deve criar nova config quando não existe")
        void deveCriarNovaConfig() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            mockOwner(orgId, userId);
            SsoConfigRequest req = new SsoConfigRequest(
                SsoProtocol.OIDC, true, "client-id", "secret",
                "https://issuer.com", null, null, null, null, Map.of("email", "email"), "empresa.com");

            SsoConfig saved = SsoConfig.builder()
                .id(UUID.randomUUID())
                .organizationId(orgId)
                .protocol(SsoProtocol.OIDC)
                .enabled(true)
                .clientId("client-id")
                .attributeMapping(Map.of("email", "email"))
                .build();

            when(ssoConfigRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());
            when(ssoConfigRepository.save(any())).thenReturn(saved);

            SsoConfigResponse resp = ssoConfigService.upsert(orgId, userId, req);

            assertThat(resp).isNotNull();
            assertThat(resp.protocol()).isEqualTo(SsoProtocol.OIDC);
        }

        @Test
        @DisplayName("deve atualizar config existente")
        void deveAtualizarConfigExistente() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            mockOwner(orgId, userId);
            SsoConfig existing = SsoConfig.builder()
                .id(UUID.randomUUID())
                .organizationId(orgId)
                .protocol(SsoProtocol.SAML)
                .enabled(false)
                .attributeMapping(Map.of())
                .build();

            SsoConfigRequest req = new SsoConfigRequest(
                SsoProtocol.OIDC, true, "new-client", "new-secret",
                "https://new-issuer.com", null, null, null, null, null, null);

            when(ssoConfigRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(existing));
            when(ssoConfigRepository.save(any())).thenAnswer(inv -> {
                SsoConfig cfg = inv.getArgument(0);
                return SsoConfig.builder()
                    .id(existing.getId())
                    .organizationId(orgId)
                    .protocol(SsoProtocol.OIDC)
                    .enabled(true)
                    .clientId("new-client")
                    .attributeMapping(Map.of())
                    .build();
            });

            SsoConfigResponse resp = ssoConfigService.upsert(orgId, userId, req);

            assertThat(resp.protocol()).isEqualTo(SsoProtocol.OIDC);
            assertThat(resp.enabled()).isTrue();
        }
    }
}
