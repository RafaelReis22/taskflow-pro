package com.taskflowpro.organization.application.service;

import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.organization.application.dto.request.InviteMemberRequest;
import com.taskflowpro.organization.application.dto.response.InvitationResponse;
import com.taskflowpro.organization.application.port.out.InvitationRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Invitation;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.InvitationStatus;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.organization.domain.enums.OrganizationPlan;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.security.util.TokenHashUtils;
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
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("InvitationService")
class InvitationServiceTest {

    @Mock InvitationRepositoryPort invitationRepository;
    @Mock OrganizationRepositoryPort organizationRepository;
    @Mock OrganizationMemberRepositoryPort memberRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock EmailServicePort emailService;
    @Mock OrganizationJoinNotifier joinNotifier;

    private InvitationService service;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        service = new InvitationService(invitationRepository, organizationRepository,
            memberRepository, userRepository, emailService, props, joinNotifier);
    }

    @Nested
    @DisplayName("invite()")
    class Invite {

        @Test
        @DisplayName("deve criar convite e enviar e-mail")
        void deveCriarConviteComSucesso() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            Organization org = org(orgId);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(userRepository.findByEmailNormalized("novo@example.com")).thenReturn(Optional.empty());
            when(invitationRepository.findPendingByEmailAndOrganization("novo@example.com", orgId))
                .thenReturn(Optional.empty());
            when(invitationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            InviteMemberRequest request = new InviteMemberRequest("novo@example.com",
                OrganizationMemberRole.MEMBER);

            InvitationResponse response = service.invite(orgId, request, adminId);

            assertThat(response.email()).isEqualTo("novo@example.com");
            assertThat(response.role()).isEqualTo(OrganizationMemberRole.MEMBER);
            assertThat(response.status()).isEqualTo(InvitationStatus.PENDING);
            verify(emailService).sendInvitation(anyString(), anyString(), anyString());
        }

        @Test
        @DisplayName("deve lançar exceção quando já existe convite pendente")
        void deveLancarExcecaoConviteDuplicado() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            Organization org = org(orgId);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);
            Invitation existing = invitation(org, "novo@example.com");

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(userRepository.findByEmailNormalized("novo@example.com")).thenReturn(Optional.empty());
            when(invitationRepository.findPendingByEmailAndOrganization("novo@example.com", orgId))
                .thenReturn(Optional.of(existing));

            InviteMemberRequest request = new InviteMemberRequest("novo@example.com",
                OrganizationMemberRole.MEMBER);

            assertThatThrownBy(() -> service.invite(orgId, request, adminId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("convite pendente");

            verify(invitationRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve lançar exceção ao convidar com papel OWNER")
        void deveLancarExcecaoRoleOwner() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            Organization org = org(orgId);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));

            InviteMemberRequest request = new InviteMemberRequest("novo@example.com",
                OrganizationMemberRole.OWNER);

            assertThatThrownBy(() -> service.invite(orgId, request, adminId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("OWNER");
        }
    }

    @Nested
    @DisplayName("acceptInvitation()")
    class AcceptInvitation {

        @Test
        @DisplayName("deve aceitar convite e adicionar usuário como membro")
        void deveAceitarConviteComSucesso() {
            UUID orgId = UUID.randomUUID();
            UUID acceptorId = UUID.randomUUID();
            Organization org = org(orgId);
            User acceptor = user(acceptorId, "novo@example.com");

            String token = TokenHashUtils.generateToken();
            String tokenHash = TokenHashUtils.hash(token);
            Invitation inv = invitation(org, "novo@example.com");
            inv.setTokenHash(tokenHash);

            when(invitationRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(inv));
            when(userRepository.findById(acceptorId)).thenReturn(Optional.of(acceptor));
            when(memberRepository.existsByOrganizationIdAndUserId(orgId, acceptorId))
                .thenReturn(false);
            when(memberRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(invitationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            InvitationResponse response = service.acceptInvitation(token, acceptorId);

            assertThat(response.status()).isEqualTo(InvitationStatus.ACCEPTED);
            verify(memberRepository).save(any(OrganizationMember.class));
        }

        @Test
        @DisplayName("deve lançar exceção quando e-mail não corresponde ao convite")
        void deveLancarExcecaoEmailDiferente() {
            UUID orgId = UUID.randomUUID();
            UUID acceptorId = UUID.randomUUID();
            Organization org = org(orgId);
            User acceptor = user(acceptorId, "outro@example.com");

            String token = TokenHashUtils.generateToken();
            String tokenHash = TokenHashUtils.hash(token);
            Invitation inv = invitation(org, "novo@example.com");
            inv.setTokenHash(tokenHash);

            when(invitationRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(inv));
            when(userRepository.findById(acceptorId)).thenReturn(Optional.of(acceptor));

            assertThatThrownBy(() -> service.acceptInvitation(token, acceptorId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("outro e-mail");
        }

        @Test
        @DisplayName("deve lançar exceção quando convite está expirado")
        void deveLancarExcecaoConviteExpirado() {
            UUID orgId = UUID.randomUUID();
            UUID acceptorId = UUID.randomUUID();
            Organization org = org(orgId);

            String token = TokenHashUtils.generateToken();
            String tokenHash = TokenHashUtils.hash(token);

            Invitation expired = Invitation.builder()
                .id(UUID.randomUUID()).organization(org)
                .email("novo@example.com").emailNormalized("novo@example.com")
                .tokenHash(tokenHash).role(OrganizationMemberRole.MEMBER)
                .status(InvitationStatus.PENDING)
                .expiresAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .invitedBy(UUID.randomUUID())
                .build();

            when(invitationRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(expired));

            assertThatThrownBy(() -> service.acceptInvitation(token, acceptorId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("expirado");
        }
    }

    @Nested
    @DisplayName("listPending()")
    class ListPending {

        @Test
        @DisplayName("deve retornar convites pendentes válidos")
        void deveListarConvitesPendentes() {
            UUID orgId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            Organization org = org(orgId);
            OrganizationMember admin = memberOf(org, adminId, OrganizationMemberRole.ADMIN);
            Invitation inv = invitation(org, "pendente@example.com");

            when(memberRepository.findByOrganizationIdAndUserId(orgId, adminId))
                .thenReturn(Optional.of(admin));
            when(invitationRepository.findAllByOrganizationIdAndStatus(orgId, InvitationStatus.PENDING))
                .thenReturn(List.of(inv));

            List<InvitationResponse> result = service.listPending(orgId, adminId);

            assertThat(result).hasSize(1);
        }
    }

    private Organization org(UUID orgId) {
        return Organization.builder()
            .id(orgId).name("Empresa").slug("empresa").ownerId(UUID.randomUUID())
            .plan(OrganizationPlan.FREE).maxMembers(5).maxProjects(3)
            .createdAt(Instant.now()).updatedAt(Instant.now()).build();
    }

    private OrganizationMember memberOf(Organization org, UUID userId, OrganizationMemberRole role) {
        return OrganizationMember.builder()
            .id(UUID.randomUUID()).organization(org)
            .user(user(userId, "user@example.com")).role(role).joinedAt(Instant.now()).build();
    }

    private User user(UUID id, String email) {
        return User.builder().id(id).firstName("João").lastName("Silva")
            .email(email).emailNormalized(email)
            .passwordHash("hash").status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now()).build();
    }

    private Invitation invitation(Organization org, String email) {
        return Invitation.builder()
            .id(UUID.randomUUID()).organization(org)
            .email(email).emailNormalized(email)
            .tokenHash(TokenHashUtils.hash(TokenHashUtils.generateToken()))
            .role(OrganizationMemberRole.MEMBER).status(InvitationStatus.PENDING)
            .invitedBy(UUID.randomUUID())
            .expiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();
    }
}
