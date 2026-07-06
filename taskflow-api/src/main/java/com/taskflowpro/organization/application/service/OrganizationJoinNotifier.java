package com.taskflowpro.organization.application.service;

import com.taskflowpro.notification.application.dto.request.CreateNotificationRequest;
import com.taskflowpro.notification.application.event.NotificationEvent;
import com.taskflowpro.notification.domain.enums.NotificationType;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.user.domain.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

// Compartilhado entre InvitationService (convite por e-mail) e
// OrgInviteLinkService (link geral) — os dois precisam avisar quem
// gerencia a organização quando alguém novo entra. Antes disso, o
// dono/admin só descobria olhando a tela de Membros manualmente. Quem
// entrou nunca é ele mesmo um gerente ainda (acabou de chegar), então
// não existe caso de auto-notificação a evitar aqui.
@Component
@RequiredArgsConstructor
public class OrganizationJoinNotifier {

    private final OrganizationMemberRepositoryPort memberRepository;
    private final ApplicationEventPublisher eventPublisher;

    public void notifyManagers(Organization org, User newMember) {
        String fullName = (newMember.getFirstName() + " " + newMember.getLastName()).trim();

        memberRepository.findAllByOrganizationId(org.getId()).stream()
            .filter(OrganizationMember::canManageMembers)
            .map(m -> m.getUser().getId())
            .forEach(managerId -> eventPublisher.publishEvent(new NotificationEvent(this,
                new CreateNotificationRequest(
                    managerId,
                    NotificationType.ORGANIZATION_INVITATION,
                    "Novo membro na organização",
                    fullName + " entrou em \"" + org.getName() + "\".",
                    "ORGANIZATION",
                    org.getId()
                ))));
    }
}
