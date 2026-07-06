package com.taskflowpro.organization.application.service;

import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.organization.application.dto.request.InviteMemberRequest;
import com.taskflowpro.organization.application.dto.response.InvitationPreviewResponse;
import com.taskflowpro.organization.application.dto.response.InvitationResponse;
import com.taskflowpro.organization.application.port.out.InvitationRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Invitation;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.InvitationStatus;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.shared.security.util.TokenHashUtils;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvitationService {

    private final InvitationRepositoryPort invitationRepository;
    private final OrganizationRepositoryPort organizationRepository;
    private final OrganizationMemberRepositoryPort memberRepository;
    private final UserRepositoryPort userRepository;
    private final EmailServicePort emailService;
    private final AppProperties appProperties;
    private final OrganizationJoinNotifier joinNotifier;

    @Transactional
    public InvitationResponse invite(UUID orgId, InviteMemberRequest request, UUID inviterId) {
        Organization org = getActiveOrg(orgId);
        assertCanManageMembers(orgId, inviterId);

        String emailNormalized = request.email().trim().toLowerCase();

        if (request.role() == OrganizationMemberRole.OWNER) {
            throw new BusinessException("Não é possível convidar alguém como OWNER",
                HttpStatus.BAD_REQUEST);
        }

        userRepository.findByEmailNormalized(emailNormalized).ifPresent(user -> {
            if (memberRepository.existsByOrganizationIdAndUserId(orgId, user.getId())) {
                throw new BusinessException("Usuário já é membro desta organização",
                    HttpStatus.CONFLICT);
            }
        });

        invitationRepository.findPendingByEmailAndOrganization(emailNormalized, orgId)
            .ifPresent(existing -> {
                throw new BusinessException("Já existe um convite pendente para este e-mail",
                    HttpStatus.CONFLICT);
            });

        String token = TokenHashUtils.generateToken();
        String tokenHash = TokenHashUtils.hash(token);

        Invitation invitation = Invitation.builder()
            .organization(org)
            .email(request.email().trim())
            .emailNormalized(emailNormalized)
            .role(request.role())
            .tokenHash(tokenHash)
            .invitedBy(inviterId)
            .expiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();

        invitation = invitationRepository.save(invitation);

        String inviteLink = appProperties.getFrontendUrl() + "/invite/" + token;
        emailService.sendInvitation(request.email(), org.getName(), inviteLink);

        log.info("Convite enviado: orgId={} email={} by={}", orgId, emailNormalized, inviterId);
        return InvitationResponse.from(invitation, inviteLink);
    }

    @Transactional
    public InvitationResponse acceptInvitation(String token, UUID acceptorId) {
        String tokenHash = TokenHashUtils.hash(token);

        Invitation invitation = invitationRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new BusinessException("Convite inválido ou expirado",
                HttpStatus.BAD_REQUEST));

        if (!invitation.isPending()) {
            throw new BusinessException("Convite expirado ou já utilizado", HttpStatus.BAD_REQUEST);
        }

        User acceptor = userRepository.findById(acceptorId)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        if (!acceptor.getEmailNormalized().equals(invitation.getEmailNormalized())) {
            throw new BusinessException("Este convite pertence a outro e-mail", HttpStatus.FORBIDDEN);
        }

        if (memberRepository.existsByOrganizationIdAndUserId(
                invitation.getOrganization().getId(), acceptorId)) {
            throw new BusinessException("Você já é membro desta organização", HttpStatus.CONFLICT);
        }

        OrganizationMember member = OrganizationMember.builder()
            .organization(invitation.getOrganization())
            .user(acceptor)
            .role(invitation.getRole())
            .invitedBy(invitation.getInvitedBy())
            .build();

        memberRepository.save(member);

        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitation.setAcceptedBy(acceptorId);
        invitation.setAcceptedAt(Instant.now());
        invitationRepository.save(invitation);

        joinNotifier.notifyManagers(invitation.getOrganization(), acceptor);

        log.info("Convite aceito: orgId={} userId={}",
            invitation.getOrganization().getId(), acceptorId);
        return InvitationResponse.from(invitation);
    }

    @Transactional
    public void cancelInvitation(UUID orgId, UUID invitationId, UUID requesterId) {
        assertCanManageMembers(orgId, requesterId);

        Invitation invitation = invitationRepository.findById(invitationId)
            .orElseThrow(() -> new ResourceNotFoundException("Convite não encontrado"));

        if (!invitation.getOrganization().getId().equals(orgId)) {
            throw new BusinessException("Convite não pertence a esta organização",
                HttpStatus.FORBIDDEN);
        }

        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new BusinessException("Apenas convites pendentes podem ser cancelados",
                HttpStatus.BAD_REQUEST);
        }

        invitation.setStatus(InvitationStatus.CANCELLED);
        invitationRepository.save(invitation);

        log.info("Convite cancelado: invitationId={} by={}", invitationId, requesterId);
    }

    @Transactional(readOnly = true)
    public List<InvitationResponse> listPending(UUID orgId, UUID requesterId) {
        assertCanManageMembers(orgId, requesterId);
        return invitationRepository
            .findAllByOrganizationIdAndStatus(orgId, InvitationStatus.PENDING)
            .stream()
            .filter(Invitation::isPending)
            .map(InvitationResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public InvitationPreviewResponse previewInvitation(String token) {
        String tokenHash = TokenHashUtils.hash(token);
        Invitation invitation = invitationRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new BusinessException("Convite inválido ou expirado", HttpStatus.BAD_REQUEST));
        if (!invitation.isPending()) {
            throw new BusinessException("Convite expirado ou já utilizado", HttpStatus.BAD_REQUEST);
        }
        return InvitationPreviewResponse.from(invitation);
    }

    private Organization getActiveOrg(UUID orgId) {
        return organizationRepository.findById(orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Organização não encontrada"));
    }

    private void assertCanManageMembers(UUID orgId, UUID requesterId) {
        OrganizationMember requester = memberRepository
            .findByOrganizationIdAndUserId(orgId, requesterId)
            .orElseThrow(() -> new BusinessException("Acesso negado", HttpStatus.FORBIDDEN));

        if (!requester.canManageMembers()) {
            throw new BusinessException("Permissão insuficiente", HttpStatus.FORBIDDEN);
        }
    }
}
