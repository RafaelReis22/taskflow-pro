package com.taskflowpro.organization.application.service;

import com.taskflowpro.notification.application.event.NotificationEvent;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrganizationJoinNotifier")
class OrganizationJoinNotifierTest {

    @Mock OrganizationMemberRepositoryPort memberRepository;
    @Mock ApplicationEventPublisher eventPublisher;

    private OrganizationJoinNotifier notifier;

    @Test
    @DisplayName("notifica cada OWNER/ADMIN da organização, ignorando MEMBER e VIEWER")
    void notificaApenasOwnerEAdmin() {
        notifier = new OrganizationJoinNotifier(memberRepository, eventPublisher);

        Organization org = Organization.builder().id(UUID.randomUUID()).name("Acme").build();
        User newMember = user("Novo", "Membro");

        OrganizationMember owner = orgMember(org, OrganizationMemberRole.OWNER);
        OrganizationMember admin = orgMember(org, OrganizationMemberRole.ADMIN);
        OrganizationMember member = orgMember(org, OrganizationMemberRole.MEMBER);
        OrganizationMember viewer = orgMember(org, OrganizationMemberRole.VIEWER);

        when(memberRepository.findAllByOrganizationId(org.getId()))
            .thenReturn(List.of(owner, admin, member, viewer));

        notifier.notifyManagers(org, newMember);

        ArgumentCaptor<NotificationEvent> captor = ArgumentCaptor.forClass(NotificationEvent.class);
        verify(eventPublisher, times(2)).publishEvent(captor.capture());

        List<UUID> notifiedUserIds = captor.getAllValues().stream()
            .map(e -> e.getRequest().userId())
            .toList();
        assertThat(notifiedUserIds).containsExactlyInAnyOrder(
            owner.getUser().getId(), admin.getUser().getId());
    }

    @Test
    @DisplayName("não notifica ninguém quando a organização não tem owner/admin cadastrado")
    void naoNotificaQuandoSemGerentes() {
        notifier = new OrganizationJoinNotifier(memberRepository, eventPublisher);

        Organization org = Organization.builder().id(UUID.randomUUID()).name("Acme").build();
        OrganizationMember member = orgMember(org, OrganizationMemberRole.MEMBER);

        when(memberRepository.findAllByOrganizationId(org.getId())).thenReturn(List.of(member));

        notifier.notifyManagers(org, user("Novo", "Membro"));

        verifyNoInteractions(eventPublisher);
    }

    private OrganizationMember orgMember(Organization org, OrganizationMemberRole role) {
        return OrganizationMember.builder()
            .organization(org)
            .user(user("Gerente", role.name()))
            .role(role)
            .build();
    }

    private User user(String firstName, String lastName) {
        return User.builder()
            .id(UUID.randomUUID())
            .email(firstName.toLowerCase() + "@test.com")
            .emailNormalized(firstName.toLowerCase() + "@test.com")
            .passwordHash("hash")
            .firstName(firstName)
            .lastName(lastName)
            .status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now())
            .build();
    }
}
