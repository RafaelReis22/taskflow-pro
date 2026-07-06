package com.taskflowpro.organization.application.service;

import com.taskflowpro.organization.application.dto.response.OrgInviteLinkPreviewResponse;
import com.taskflowpro.organization.application.dto.response.OrgInviteLinkResponse;
import com.taskflowpro.organization.application.port.out.OrgInviteLinkRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.entity.OrgInviteLink;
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

import java.util.UUID;

// Complementa o convite por e-mail (InvitationService) — não substitui.
// Um único link reutilizável por organização, sempre papel MEMBER, que
// o dono/admin liga/desliga ou regenera a qualquer momento. Existe
// porque depender só de entrega de e-mail é frágil (spam, atraso,
// provedor bloqueando remetente novo) — o link funciona por qualquer
// canal (WhatsApp, Slack, etc) sem precisar saber o e-mail de quem vai
// entrar com antecedência.
@Slf4j
@Service
@RequiredArgsConstructor
public class OrgInviteLinkService {

    private final OrgInviteLinkRepositoryPort linkRepository;
    private final OrganizationRepositoryPort organizationRepository;
    private final OrganizationMemberRepositoryPort memberRepository;
    private final UserRepositoryPort userRepository;
    private final AppProperties appProperties;
    private final OrganizationJoinNotifier joinNotifier;

    @Transactional
    public OrgInviteLinkResponse getOrCreate(UUID orgId, UUID requesterId) {
        Organization org = getActiveOrg(orgId);
        assertCanManageMembers(orgId, requesterId);

        OrgInviteLink link = linkRepository.findByOrganizationId(orgId)
            .orElseGet(() -> createNew(org, requesterId));

        return toResponse(link);
    }

    @Transactional
    public OrgInviteLinkResponse regenerate(UUID orgId, UUID requesterId) {
        Organization org = getActiveOrg(orgId);
        assertCanManageMembers(orgId, requesterId);

        OrgInviteLink link = linkRepository.findByOrganizationId(orgId)
            .orElseGet(() -> createNew(org, requesterId));

        // Regenerar invalida o link antigo — quem tinha o link anterior
        // (ex: colado num grupo público por engano) não consegue mais usá-lo.
        link.setToken(TokenHashUtils.generateToken());
        link = linkRepository.save(link);

        log.info("Link de convite regenerado: orgId={} by={}", orgId, requesterId);
        return toResponse(link);
    }

    @Transactional
    public OrgInviteLinkResponse setEnabled(UUID orgId, UUID requesterId, boolean enabled) {
        assertCanManageMembers(orgId, requesterId);

        OrgInviteLink link = linkRepository.findByOrganizationId(orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Link de convite não encontrado"));

        link.setEnabled(enabled);
        link = linkRepository.save(link);

        log.info("Link de convite {}: orgId={} by={}", enabled ? "ativado" : "desativado", orgId, requesterId);
        return toResponse(link);
    }

    @Transactional(readOnly = true)
    public OrgInviteLinkPreviewResponse preview(String token) {
        OrgInviteLink link = findByRawToken(token);
        if (!link.isEnabled()) {
            throw new BusinessException("Este link de convite foi desativado", HttpStatus.BAD_REQUEST);
        }
        return OrgInviteLinkPreviewResponse.from(link);
    }

    @Transactional
    public void join(String token, UUID joinerId) {
        OrgInviteLink link = findByRawToken(token);
        if (!link.isEnabled()) {
            throw new BusinessException("Este link de convite foi desativado", HttpStatus.BAD_REQUEST);
        }

        Organization org = link.getOrganization();
        UUID orgId = org.getId();

        if (memberRepository.existsByOrganizationIdAndUserId(orgId, joinerId)) {
            throw new BusinessException("Você já é membro desta organização", HttpStatus.CONFLICT);
        }

        // MemberService.addMember() já aplicava esse limite pro caminho de
        // adicionar um membro existente diretamente — o aceite de convite
        // por e-mail (InvitationService.acceptInvitation) não aplicava,
        // gap pré-existente fora do escopo desta mudança. Esse link novo
        // não deveria repetir a mesma lacuna.
        int currentCount = memberRepository.countByOrganizationId(orgId);
        int maxMembers = org.getMaxMembers();
        if (maxMembers != -1 && currentCount >= maxMembers) {
            throw new BusinessException(
                "Limite de membros atingido (%d/%d). Peça para o dono da organização fazer upgrade do plano."
                    .formatted(currentCount, maxMembers),
                HttpStatus.UNPROCESSABLE_ENTITY);
        }

        User joiner = userRepository.findById(joinerId)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        OrganizationMember member = OrganizationMember.builder()
            .organization(org)
            .user(joiner)
            .role(OrganizationMemberRole.MEMBER)
            .build();

        memberRepository.save(member);
        joinNotifier.notifyManagers(org, joiner);

        log.info("Membro entrou via link de convite: orgId={} userId={}", orgId, joinerId);
    }

    private OrgInviteLink findByRawToken(String token) {
        return linkRepository.findByToken(token)
            .orElseThrow(() -> new BusinessException("Link de convite inválido", HttpStatus.BAD_REQUEST));
    }

    private OrgInviteLink createNew(Organization org, UUID requesterId) {
        OrgInviteLink link = OrgInviteLink.builder()
            .organization(org)
            .token(TokenHashUtils.generateToken())
            .createdBy(requesterId)
            .build();
        return linkRepository.save(link);
    }

    private OrgInviteLinkResponse toResponse(OrgInviteLink link) {
        String inviteLink = appProperties.getFrontendUrl() + "/join/" + link.getToken();
        return OrgInviteLinkResponse.from(link, inviteLink);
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
