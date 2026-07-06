package com.taskflowpro.organization.application.service;

import com.taskflowpro.organization.application.dto.request.UpdateMemberRoleRequest;
import com.taskflowpro.organization.application.dto.response.OrganizationMemberResponse;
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
@DisplayName("MemberService")
class MemberServiceTest {

    @Mock OrganizationRepositoryPort organizationRepository;
    @Mock OrganizationMemberRepositoryPort memberRepository;
    @Mock UserRepositoryPort userRepository;

    private MemberService service;

    @BeforeEach
    void setUp() {
        service = new MemberService(organizationRepository, memberRepository, userRepository);
    }

    @Nested
    @DisplayName("addMember()")
    class AddMember {

        @Test
        @DisplayName("deve adicionar membro quando admin faz a requisição")
        void deveAdicionarMembro() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID newUserId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 5);
            User newUser = user(newUserId);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.existsByOrganizationIdAndUserId(orgId, newUserId))
                .thenReturn(false);
            when(memberRepository.countByOrganizationId(orgId)).thenReturn(2);
            when(userRepository.findById(newUserId)).thenReturn(Optional.of(newUser));
            when(memberRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            OrganizationMemberResponse response =
                service.addMember(orgId, newUserId, OrganizationMemberRole.MEMBER, adminId);

            assertThat(response.role()).isEqualTo(OrganizationMemberRole.MEMBER);
        }

        @Test
        @DisplayName("deve lançar exceção quando limite de membros é atingido")
        void deveLancarExcecaoLimiteMembros() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID newUserId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 2);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.existsByOrganizationIdAndUserId(orgId, newUserId))
                .thenReturn(false);
            when(memberRepository.countByOrganizationId(orgId)).thenReturn(2);

            assertThatThrownBy(() ->
                service.addMember(orgId, newUserId, OrganizationMemberRole.MEMBER, adminId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Limite de membros");
        }

        @Test
        @DisplayName("deve lançar exceção ao tentar adicionar OWNER")
        void deveLancarExcecaoRoleOwner() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID newUserId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 10);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.existsByOrganizationIdAndUserId(orgId, newUserId))
                .thenReturn(false);
            when(memberRepository.countByOrganizationId(orgId)).thenReturn(1);

            assertThatThrownBy(() ->
                service.addMember(orgId, newUserId, OrganizationMemberRole.OWNER, adminId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("OWNER");
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário já é membro")
        void deveLancarExcecaoQuandoJaEhMembro() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID newUserId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 10);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.existsByOrganizationIdAndUserId(orgId, newUserId))
                .thenReturn(true);

            assertThatThrownBy(() ->
                service.addMember(orgId, newUserId, OrganizationMemberRole.MEMBER, adminId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("já é membro");
        }

        @Test
        @DisplayName("deve permitir adicionar membro sem limite quando maxMembers é ilimitado")
        void devePermitirAdicionarQuandoIlimitado() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID newUserId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), -1);
            User newUser = user(newUserId);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.existsByOrganizationIdAndUserId(orgId, newUserId))
                .thenReturn(false);
            when(memberRepository.countByOrganizationId(orgId)).thenReturn(1000);
            when(userRepository.findById(newUserId)).thenReturn(Optional.of(newUser));
            when(memberRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            OrganizationMemberResponse response =
                service.addMember(orgId, newUserId, OrganizationMemberRole.MEMBER, adminId);

            assertThat(response.role()).isEqualTo(OrganizationMemberRole.MEMBER);
        }

        @Test
        @DisplayName("deve lançar exceção quando organização não existe")
        void deveLancarExcecaoQuandoOrganizacaoNaoExiste() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID newUserId = UUID.randomUUID();

            when(organizationRepository.findById(orgId)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                service.addMember(orgId, newUserId, OrganizationMemberRole.MEMBER, adminId))
                .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("deve lançar exceção quando requisitante não tem permissão para gerenciar membros")
        void deveLancarExcecaoSemPermissao() {
            UUID orgId = UUID.randomUUID();
            UUID requesterId = UUID.randomUUID();
            UUID newUserId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 10);
            OrganizationMember viewer = memberOf(org, requesterId, OrganizationMemberRole.VIEWER);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, requesterId))
                .thenReturn(Optional.of(viewer));

            assertThatThrownBy(() ->
                service.addMember(orgId, newUserId, OrganizationMemberRole.MEMBER, requesterId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Permissão insuficiente");
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário alvo não existe")
        void deveLancarExcecaoQuandoUsuarioAlvoNaoExiste() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID newUserId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 10);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.existsByOrganizationIdAndUserId(orgId, newUserId))
                .thenReturn(false);
            when(memberRepository.countByOrganizationId(orgId)).thenReturn(1);
            when(userRepository.findById(newUserId)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                service.addMember(orgId, newUserId, OrganizationMemberRole.MEMBER, adminId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("updateRole()")
    class UpdateRole {

        @Test
        @DisplayName("deve atualizar papel do membro quando admin faz a requisição")
        void deveAtualizarPapelDoMembro() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 10);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);
            OrganizationMember target = memberOf(org, targetId, OrganizationMemberRole.MEMBER);

            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, targetId))
                .thenReturn(Optional.of(target));

            OrganizationMemberResponse response = service.updateRole(
                orgId, targetId, new UpdateMemberRoleRequest(OrganizationMemberRole.ADMIN), adminId);

            assertThat(response.role()).isEqualTo(OrganizationMemberRole.ADMIN);
            verify(memberRepository).updateRole(orgId, targetId, OrganizationMemberRole.ADMIN);
        }

        @Test
        @DisplayName("deve lançar exceção ao tentar alterar papel do proprietário")
        void deveLancarExcecaoAoAlterarPapelDoProprietario() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Organization org = org(orgId, ownerId, 10);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);
            OrganizationMember owner = memberOf(org, ownerId, OrganizationMemberRole.OWNER);

            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, ownerId))
                .thenReturn(Optional.of(owner));

            assertThatThrownBy(() -> service.updateRole(
                orgId, ownerId, new UpdateMemberRoleRequest(OrganizationMemberRole.MEMBER), adminId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("proprietário não pode ser alterado");
        }

        @Test
        @DisplayName("deve lançar exceção ao tentar definir novo papel como OWNER")
        void deveLancarExcecaoAoDefinirNovoPapelComoOwner() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 10);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);
            OrganizationMember target = memberOf(org, targetId, OrganizationMemberRole.MEMBER);

            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, targetId))
                .thenReturn(Optional.of(target));

            assertThatThrownBy(() -> service.updateRole(
                orgId, targetId, new UpdateMemberRoleRequest(OrganizationMemberRole.OWNER), adminId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("transferência de ownership");
        }

        @Test
        @DisplayName("deve lançar exceção quando membro alvo não é encontrado")
        void deveLancarExcecaoQuandoMembroAlvoNaoEncontrado() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 10);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);

            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, targetId))
                .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.updateRole(
                orgId, targetId, new UpdateMemberRoleRequest(OrganizationMemberRole.ADMIN), adminId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("removeMember()")
    class RemoveMember {

        @Test
        @DisplayName("deve remover membro quando admin faz a requisição")
        void deveRemoverMembro() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 5);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);
            OrganizationMember target = memberOf(org, targetId, OrganizationMemberRole.MEMBER);

            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, targetId))
                .thenReturn(Optional.of(target));

            service.removeMember(orgId, targetId, adminId);

            verify(memberRepository).delete(target);
        }

        @Test
        @DisplayName("deve lançar exceção ao tentar remover o OWNER")
        void deveLancarExcecaoRemoverOwner() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Organization org = org(orgId, ownerId, 5);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);
            OrganizationMember owner = memberOf(org, ownerId, OrganizationMemberRole.OWNER);

            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, ownerId))
                .thenReturn(Optional.of(owner));

            assertThatThrownBy(() -> service.removeMember(orgId, ownerId, adminId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("proprietário não pode ser removido");

            verify(memberRepository, never()).delete(any());
        }

        @Test
        @DisplayName("deve lançar exceção quando requisitante tenta se autoremover")
        void deveLancarExcecaoAoAutoremover() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 5);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);

            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));

            assertThatThrownBy(() -> service.removeMember(orgId, adminId, adminId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("endpoint de saída");
        }

        @Test
        @DisplayName("deve lançar exceção quando membro alvo não é encontrado")
        void deveLancarExcecaoQuandoMembroNaoEncontrado() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 5);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);

            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, targetId))
                .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.removeMember(orgId, targetId, adminId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("leaveOrganization()")
    class LeaveOrganization {

        @Test
        @DisplayName("deve lançar exceção quando owner tenta sair")
        void deveLancarExcecaoOwnerSair() {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Organization org = org(orgId, ownerId, 5);
            OrganizationMember owner = memberOf(org, ownerId, OrganizationMemberRole.OWNER);

            when(memberRepository.findByOrganizationIdAndUserId(orgId, ownerId))
                .thenReturn(Optional.of(owner));

            assertThatThrownBy(() -> service.leaveOrganization(orgId, ownerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ownership");
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário não é membro")
        void deveLancarExcecaoNaoMembro() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            when(memberRepository.findByOrganizationIdAndUserId(orgId, userId))
                .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.leaveOrganization(orgId, userId))
                .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("deve remover membro comum que decide sair da organização")
        void deveRemoverMembroComumQueSai() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 5);
            OrganizationMember member = memberOf(org, userId, OrganizationMemberRole.MEMBER);

            when(memberRepository.findByOrganizationIdAndUserId(orgId, userId))
                .thenReturn(Optional.of(member));

            service.leaveOrganization(orgId, userId);

            verify(memberRepository).delete(member);
        }
    }

    @Nested
    @DisplayName("listMembers()")
    class ListMembers {

        @Test
        @DisplayName("deve listar membros quando requisitante é membro")
        void deveListarMembros() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Organization org = org(orgId, userId, 5);
            OrganizationMember member = memberOf(org, userId, OrganizationMemberRole.MEMBER);

            when(memberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(memberRepository.findAllByOrganizationId(orgId)).thenReturn(List.of(member));

            List<OrganizationMemberResponse> result = service.listMembers(orgId, userId);

            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("deve lançar exceção quando requisitante não é membro da organização")
        void deveLancarExcecaoQuandoRequisitanteNaoEhMembro() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            when(memberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(false);

            assertThatThrownBy(() -> service.listMembers(orgId, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Acesso negado");
        }
    }

    private Organization org(UUID orgId, UUID ownerId, int maxMembers) {
        return Organization.builder()
            .id(orgId).name("Empresa").slug("empresa").ownerId(ownerId)
            .plan(OrganizationPlan.FREE).maxMembers(maxMembers).maxProjects(3)
            .createdAt(Instant.now()).updatedAt(Instant.now()).build();
    }

    private OrganizationMember memberOf(Organization org, UUID userId, OrganizationMemberRole role) {
        return OrganizationMember.builder()
            .id(UUID.randomUUID()).organization(org)
            .user(user(userId)).role(role).joinedAt(Instant.now()).build();
    }

    private User user(UUID id) {
        return User.builder().id(id).firstName("João").lastName("Silva")
            .email("user@example.com").emailNormalized("user@example.com")
            .passwordHash("hash").status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now()).build();
    }
}
