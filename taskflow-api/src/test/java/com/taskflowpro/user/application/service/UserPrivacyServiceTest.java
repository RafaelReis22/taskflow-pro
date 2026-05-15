package com.taskflowpro.user.application.service;

import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.organization.infrastructure.persistence.OrganizationMemberJpaRepository;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.user.application.dto.response.UserDataExportResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserPrivacyService")
class UserPrivacyServiceTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private OrganizationMemberJpaRepository orgMemberRepository;

    @InjectMocks
    private UserPrivacyService userPrivacyService;

    private UUID userId;
    private User usuario;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        usuario = User.builder()
                .id(userId)
                .email("test@example.com")
                .emailNormalized("test@example.com")
                .firstName("João")
                .lastName("Silva")
                .passwordHash("hash")
                .status(UserStatus.ACTIVE)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    @Nested
    @DisplayName("exportarDadosPessoais")
    class ExportarDadosPessoais {

        @Test
        @DisplayName("deve exportar dados do usuário com organizações")
        void deveExportarComOrganizacoes() {
            Organization org = new Organization();
            org.setId(UUID.randomUUID());
            org.setName("Minha Empresa");
            org.setSlug("minha-empresa");

            OrganizationMember membro = new OrganizationMember();
            membro.setOrganization(org);
            membro.setRole(OrganizationMemberRole.ADMIN);
            membro.setJoinedAt(Instant.now());

            when(userRepository.findById(userId)).thenReturn(Optional.of(usuario));
            when(orgMemberRepository.findAllByUserId(userId)).thenReturn(List.of(membro));

            UserDataExportResponse resultado = userPrivacyService.exportarDadosPessoais(userId);

            assertThat(resultado.perfil().email()).isEqualTo("test@example.com");
            assertThat(resultado.perfil().firstName()).isEqualTo("João");
            assertThat(resultado.organizacoes()).hasSize(1);
            assertThat(resultado.organizacoes().get(0).nome()).isEqualTo("Minha Empresa");
            assertThat(resultado.organizacoes().get(0).papel()).isEqualTo("ADMIN");
            assertThat(resultado.geradoEm()).isNotNull();
        }

        @Test
        @DisplayName("deve exportar com lista vazia quando usuário não tem organizações")
        void deveExportarSemOrganizacoes() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(usuario));
            when(orgMemberRepository.findAllByUserId(userId)).thenReturn(List.of());

            UserDataExportResponse resultado = userPrivacyService.exportarDadosPessoais(userId);

            assertThat(resultado.perfil().id()).isEqualTo(userId);
            assertThat(resultado.organizacoes()).isEmpty();
        }

        @Test
        @DisplayName("deve lançar BusinessException quando usuário não encontrado")
        void deveLancarExcecaoUsuarioNaoEncontrado() {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userPrivacyService.exportarDadosPessoais(userId))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Usuário não encontrado");
        }
    }

    @Nested
    @DisplayName("anonimizarConta")
    class AnonimizarConta {

        @Test
        @DisplayName("deve anonimizar todos os dados pessoais do usuário")
        void deveAnonimizarDadosPessoais() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(usuario));
            when(userRepository.save(any())).thenReturn(usuario);

            userPrivacyService.anonimizarConta(userId);

            verify(userRepository).save(any());
            assertThat(usuario.getEmail()).contains("anonymized-");
            assertThat(usuario.getEmail()).contains("@deleted.taskflow.local");
            assertThat(usuario.getFirstName()).isEqualTo("Conta");
            assertThat(usuario.getLastName()).isEqualTo("Removida");
            assertThat(usuario.getAvatarUrl()).isNull();
            assertThat(usuario.getPasswordHash()).isEqualTo("[REMOVIDO]");
            assertThat(usuario.getStatus()).isEqualTo(UserStatus.DEACTIVATED);
            assertThat(usuario.getDeletedAt()).isNotNull();
        }

        @Test
        @DisplayName("deve lançar BusinessException quando conta já foi removida")
        void deveLancarExcecaoContaJaRemovida() {
            usuario.setDeletedAt(Instant.now());
            when(userRepository.findById(userId)).thenReturn(Optional.of(usuario));

            assertThatThrownBy(() -> userPrivacyService.anonimizarConta(userId))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Conta já foi removida");

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve lançar BusinessException quando usuário não encontrado")
        void deveLancarExcecaoUsuarioNaoEncontrado() {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userPrivacyService.anonimizarConta(userId))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Usuário não encontrado");
        }
    }
}
