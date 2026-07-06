package com.taskflowpro.organization.application.service;

import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.application.dto.request.UpdateOrganizationRequest;
import com.taskflowpro.organization.application.dto.response.OrganizationResponse;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.organization.domain.enums.OrganizationPlan;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
@DisplayName("OrganizationService")
class OrganizationServiceTest {

    @Mock OrganizationRepositoryPort organizationRepository;
    @Mock OrganizationMemberRepositoryPort memberRepository;
    @Mock UserRepositoryPort userRepository;

    private OrganizationService service;

    @BeforeEach
    void setUp() {
        service = new OrganizationService(organizationRepository, memberRepository, userRepository);
    }

    @Nested
    @DisplayName("create()")
    class Create {

        @Test
        @DisplayName("deve criar organização e adicionar owner como membro")
        void deveCriarOrganizacaoComSucesso() {
            UUID ownerId = UUID.randomUUID();
            User owner = activeUser(ownerId);
            CreateOrganizationRequest request =
                new CreateOrganizationRequest("Minha Empresa", "minha-empresa", null, null);

            when(organizationRepository.existsBySlug("minha-empresa")).thenReturn(false);
            when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner));
            when(organizationRepository.save(any())).thenAnswer(inv -> {
                Organization o = inv.getArgument(0);
                o = Organization.builder()
                    .id(UUID.randomUUID())
                    .name(o.getName())
                    .slug(o.getSlug())
                    .ownerId(ownerId)
                    .plan(OrganizationPlan.FREE)
                    .maxMembers(5)
                    .maxProjects(3)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();
                return o;
            });
            when(memberRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            OrganizationResponse response = service.create(request, ownerId);

            assertThat(response.name()).isEqualTo("Minha Empresa");
            assertThat(response.slug()).isEqualTo("minha-empresa");
            assertThat(response.plan()).isEqualTo(OrganizationPlan.FREE);

            ArgumentCaptor<OrganizationMember> memberCaptor =
                ArgumentCaptor.forClass(OrganizationMember.class);
            verify(memberRepository).save(memberCaptor.capture());
            assertThat(memberCaptor.getValue().getRole()).isEqualTo(OrganizationMemberRole.OWNER);
        }

        @Test
        @DisplayName("deve lançar exceção quando slug já está em uso")
        void deveLancarExcecaoSlugDuplicado() {
            UUID ownerId = UUID.randomUUID();
            CreateOrganizationRequest request =
                new CreateOrganizationRequest("Empresa", "slug-existente", null, null);

            when(organizationRepository.existsBySlug("slug-existente")).thenReturn(true);

            assertThatThrownBy(() -> service.create(request, ownerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Slug já está em uso");

            verify(organizationRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário proprietário não é encontrado")
        void deveLancarExcecaoUsuarioNaoEncontrado() {
            UUID ownerId = UUID.randomUUID();
            CreateOrganizationRequest request =
                new CreateOrganizationRequest("Empresa", "empresa", null, null);

            when(organizationRepository.existsBySlug("empresa")).thenReturn(false);
            when(userRepository.findById(ownerId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(request, ownerId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("findById()")
    class FindById {

        @Test
        @DisplayName("deve retornar organização quando requisitante é membro")
        void deveRetornarOrganizacao() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID());

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);

            OrganizationResponse response = service.findById(orgId, userId);

            assertThat(response.id()).isEqualTo(orgId);
        }

        @Test
        @DisplayName("deve lançar exceção quando requisitante não é membro")
        void deveLancarExcecaoQuandoNaoMembro() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID());

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(false);

            assertThatThrownBy(() -> service.findById(orgId, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Acesso negado");
        }
    }

    @Nested
    @DisplayName("findBySlug()")
    class FindBySlug {

        @Test
        @DisplayName("deve retornar organização pelo slug quando requisitante é membro")
        void deveRetornarOrganizacaoPeloSlug() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID());

            when(organizationRepository.findBySlug("empresa-x")).thenReturn(Optional.of(org));
            when(memberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);

            OrganizationResponse response = service.findBySlug("empresa-x", userId);

            assertThat(response.id()).isEqualTo(orgId);
        }

        @Test
        @DisplayName("deve lançar exceção quando slug não é encontrado")
        void deveLancarExcecaoSlugNaoEncontrado() {
            UUID userId = UUID.randomUUID();
            when(organizationRepository.findBySlug("inexistente")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.findBySlug("inexistente", userId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("update()")
    class Update {

        @Test
        @DisplayName("deve atualizar organização quando requisitante é admin")
        void deveAtualizarOrganizacao() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            Organization org = org(orgId, adminId);
            OrganizationMember admin = member(org, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(organizationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateOrganizationRequest request = new UpdateOrganizationRequest("Novo Nome", null, null);
            OrganizationResponse response = service.update(orgId, request, adminId);

            assertThat(response.name()).isEqualTo("Novo Nome");
        }

        @Test
        @DisplayName("deve atualizar logoUrl e website quando informados")
        void deveAtualizarLogoEWebsite() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            Organization org = org(orgId, adminId);
            OrganizationMember admin = member(org, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(organizationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateOrganizationRequest request = new UpdateOrganizationRequest(
                null, "https://cdn/logo.png", "https://empresa.com");
            service.update(orgId, request, adminId);

            assertThat(org.getLogoUrl()).isEqualTo("https://cdn/logo.png");
            assertThat(org.getWebsite()).isEqualTo("https://empresa.com");
        }

        @Test
        @DisplayName("deve lançar exceção quando requisitante é MEMBER")
        void deveLancarExcecaoSemPermissao() {
            UUID orgId = UUID.randomUUID();
            UUID memberId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID());
            OrganizationMember member = member(org, memberId, OrganizationMemberRole.MEMBER);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, memberId))
                .thenReturn(Optional.of(member));

            UpdateOrganizationRequest request = new UpdateOrganizationRequest("Novo Nome", null, null);

            assertThatThrownBy(() -> service.update(orgId, request, memberId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Permissão insuficiente");
        }

        @Test
        @DisplayName("deve lançar exceção quando requisitante não é membro da organização")
        void deveLancarExcecaoQuandoRequisitanteNaoEhMembro() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID());

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, userId)).thenReturn(Optional.empty());

            UpdateOrganizationRequest request = new UpdateOrganizationRequest("Novo Nome", null, null);

            assertThatThrownBy(() -> service.update(orgId, request, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Acesso negado");
        }
    }

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("deve excluir organização quando requisitante é owner")
        void deveExcluirOrganizacao() {
            UUID ownerId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            Organization org = org(orgId, ownerId);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));

            service.delete(orgId, ownerId);

            verify(organizationRepository).softDelete(orgId, ownerId);
        }

        @Test
        @DisplayName("deve lançar exceção quando não é o owner")
        void deveLancarExcecaoNaoOwner() {
            UUID ownerId = UUID.randomUUID();
            UUID outroId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            Organization org = org(orgId, ownerId);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));

            assertThatThrownBy(() -> service.delete(orgId, outroId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("proprietário");
        }

        @Test
        @DisplayName("deve lançar exceção quando organização não existe")
        void deveLancarExcecaoOrgNaoEncontrada() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            when(organizationRepository.findById(orgId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(orgId, userId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("findUserOrganizations()")
    class FindUserOrganizations {

        @Test
        @DisplayName("deve retornar lista de organizações do usuário")
        void deveRetornarOrganizacoes() {
            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            Organization org = org(orgId, userId);
            User user = activeUser(userId);
            OrganizationMember member = member(org, userId, OrganizationMemberRole.OWNER);
            member.setUser(user);

            when(memberRepository.findAllByUserId(userId)).thenReturn(List.of(member));

            List<OrganizationResponse> result = service.findUserOrganizations(userId);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).id()).isEqualTo(orgId);
        }

        @Test
        @DisplayName("deve retornar lista vazia quando usuário não tem organizações")
        void deveRetornarListaVazia() {
            UUID userId = UUID.randomUUID();
            when(memberRepository.findAllByUserId(userId)).thenReturn(List.of());

            List<OrganizationResponse> result = service.findUserOrganizations(userId);

            assertThat(result).isEmpty();
        }
    }

    private User activeUser(UUID id) {
        return User.builder()
            .id(id)
            .email("user@example.com")
            .emailNormalized("user@example.com")
            .firstName("João")
            .lastName("Silva")
            .passwordHash("hash")
            .status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now())
            .build();
    }

    private Organization org(UUID orgId, UUID ownerId) {
        return Organization.builder()
            .id(orgId)
            .name("Empresa Teste")
            .slug("empresa-teste")
            .ownerId(ownerId)
            .plan(OrganizationPlan.FREE)
            .maxMembers(5)
            .maxProjects(3)
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
    }

    private OrganizationMember member(Organization org, UUID userId, OrganizationMemberRole role) {
        return OrganizationMember.builder()
            .id(UUID.randomUUID())
            .organization(org)
            .user(User.builder().id(userId).firstName("João").lastName("Silva")
                .email("user@example.com").build())
            .role(role)
            .joinedAt(Instant.now())
            .build();
    }
}
