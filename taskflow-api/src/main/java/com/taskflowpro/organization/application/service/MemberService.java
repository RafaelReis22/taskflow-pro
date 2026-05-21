package com.taskflowpro.organization.application.service;

import com.taskflowpro.organization.application.dto.request.UpdateMemberRoleRequest;
import com.taskflowpro.organization.application.dto.response.OrganizationMemberResponse;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberService {

    private final OrganizationRepositoryPort organizationRepository;
    private final OrganizationMemberRepositoryPort memberRepository;
    private final UserRepositoryPort userRepository;

    @Transactional(readOnly = true)
    public List<OrganizationMemberResponse> listMembers(UUID orgId, UUID requesterId) {
        assertMember(orgId, requesterId);
        return memberRepository.findAllByOrganizationId(orgId).stream()
            .map(OrganizationMemberResponse::from)
            .toList();
    }

    @Transactional
    public OrganizationMemberResponse addMember(UUID orgId, UUID targetUserId,
                                                OrganizationMemberRole role, UUID requesterId) {
        Organization org = getActiveOrg(orgId);
        assertCanManageMembers(orgId, requesterId);

        if (memberRepository.existsByOrganizationIdAndUserId(orgId, targetUserId)) {
            throw new BusinessException("Usuário já é membro desta organização", HttpStatus.CONFLICT);
        }

        int currentCount = memberRepository.countByOrganizationId(orgId);
        int maxMembers = org.getMaxMembers();
        if (maxMembers != -1 && currentCount >= maxMembers) {
            throw new BusinessException(
                "Limite de membros atingido (%d/%d). Faça upgrade do plano."
                    .formatted(currentCount, maxMembers),
                HttpStatus.UNPROCESSABLE_ENTITY);
        }

        if (role == OrganizationMemberRole.OWNER) {
            throw new BusinessException("Não é possível atribuir o papel de OWNER diretamente",
                HttpStatus.BAD_REQUEST);
        }

        User targetUser = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        OrganizationMember member = OrganizationMember.builder()
            .organization(org)
            .user(targetUser)
            .role(role)
            .invitedBy(requesterId)
            .build();

        member = memberRepository.save(member);
        log.info("Membro adicionado: orgId={} userId={} role={}", orgId, targetUserId, role);
        return OrganizationMemberResponse.from(member);
    }

    @Transactional
    public OrganizationMemberResponse updateRole(UUID orgId, UUID targetUserId,
                                                 UpdateMemberRoleRequest request, UUID requesterId) {
        assertCanManageMembers(orgId, requesterId);

        OrganizationMember target = memberRepository.findByOrganizationIdAndUserId(orgId, targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Membro não encontrado"));

        if (target.isOwner()) {
            throw new BusinessException("O papel do proprietário não pode ser alterado",
                HttpStatus.FORBIDDEN);
        }

        if (request.role() == OrganizationMemberRole.OWNER) {
            throw new BusinessException("Use a transferência de ownership para definir um novo proprietário",
                HttpStatus.BAD_REQUEST);
        }

        memberRepository.updateRole(orgId, targetUserId, request.role());
        target.setRole(request.role());

        log.info("Papel alterado: orgId={} userId={} novoRole={}", orgId, targetUserId, request.role());
        return OrganizationMemberResponse.from(target);
    }

    @Transactional
    public void removeMember(UUID orgId, UUID targetUserId, UUID requesterId) {
        assertCanManageMembers(orgId, requesterId);

        OrganizationMember target = memberRepository.findByOrganizationIdAndUserId(orgId, targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Membro não encontrado"));

        if (target.isOwner()) {
            throw new BusinessException("O proprietário não pode ser removido", HttpStatus.FORBIDDEN);
        }

        if (targetUserId.equals(requesterId)) {
            throw new BusinessException("Use o endpoint de saída para sair da organização",
                HttpStatus.BAD_REQUEST);
        }

        memberRepository.delete(target);
        log.info("Membro removido: orgId={} userId={} by={}", orgId, targetUserId, requesterId);
    }

    @Transactional
    public void leaveOrganization(UUID orgId, UUID userId) {
        OrganizationMember member = memberRepository.findByOrganizationIdAndUserId(orgId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Você não é membro desta organização"));

        if (member.isOwner()) {
            throw new BusinessException(
                "O proprietário não pode sair. Transfira o ownership antes.", HttpStatus.FORBIDDEN);
        }

        memberRepository.delete(member);
        log.info("Usuário saiu da organização: orgId={} userId={}", orgId, userId);
    }

    private Organization getActiveOrg(UUID orgId) {
        return organizationRepository.findById(orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Organização não encontrada"));
    }

    private void assertMember(UUID orgId, UUID userId) {
        if (!memberRepository.existsByOrganizationIdAndUserId(orgId, userId)) {
            throw new BusinessException("Acesso negado", HttpStatus.FORBIDDEN);
        }
    }

    private void assertCanManageMembers(UUID orgId, UUID requesterId) {
        OrganizationMember requester = memberRepository.findByOrganizationIdAndUserId(orgId, requesterId)
            .orElseThrow(() -> new BusinessException("Acesso negado", HttpStatus.FORBIDDEN));

        if (!requester.canManageMembers()) {
            throw new BusinessException("Permissão insuficiente", HttpStatus.FORBIDDEN);
        }
    }
}
