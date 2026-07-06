package com.taskflowpro.project.application.service;

import com.taskflowpro.notification.application.dto.request.CreateNotificationRequest;
import com.taskflowpro.notification.application.event.NotificationEvent;
import com.taskflowpro.notification.domain.enums.NotificationType;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.project.application.dto.request.AddProjectMemberRequest;
import com.taskflowpro.project.application.dto.request.UpdateProjectMemberRoleRequest;
import com.taskflowpro.project.application.dto.response.ProjectMemberResponse;
import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.entity.ProjectMember;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMemberService {

    private final ProjectRepositoryPort projectRepository;
    private final ProjectMemberRepositoryPort projectMemberRepository;
    private final OrganizationMemberRepositoryPort orgMemberRepository;
    private final UserRepositoryPort userRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> listMembers(UUID orgId, UUID projectId, UUID requesterId) {
        Project project = getProjectInOrg(orgId, projectId);
        assertProjectMember(project.getId(), requesterId);
        return projectMemberRepository.findAllByProjectId(projectId).stream()
            .map(ProjectMemberResponse::from)
            .toList();
    }

    @Transactional
    public ProjectMemberResponse addMember(UUID orgId, UUID projectId,
                                           AddProjectMemberRequest request, UUID requesterId) {
        Project project = getProjectInOrg(orgId, projectId);
        assertProjectManager(project.getId(), requesterId);

        UUID targetUserId = request.userId();

        if (!orgMemberRepository.existsByOrganizationIdAndUserId(orgId, targetUserId)) {
            throw new BusinessException(
                "Usuário não é membro da organização", HttpStatus.BAD_REQUEST);
        }

        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, targetUserId)) {
            throw new BusinessException("Usuário já é membro do projeto", HttpStatus.CONFLICT);
        }

        User targetUser = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        ProjectMember member = ProjectMember.builder()
            .project(project)
            .user(targetUser)
            .role(request.role())
            .addedBy(requesterId)
            .build();

        ProjectMember saved = projectMemberRepository.save(member);
        log.info("Membro adicionado ao projeto: userId={}, projectId={}, role={}",
            targetUserId, projectId, request.role());

        // NotificationType.PROJECT_INVITATION já existia no enum, mas nunca
        // era disparado em lugar nenhum — quem fosse adicionado a um
        // projeto não ficava sabendo, precisava descobrir sozinho navegando.
        if (!targetUserId.equals(requesterId)) {
            eventPublisher.publishEvent(new NotificationEvent(this,
                new CreateNotificationRequest(
                    targetUserId,
                    NotificationType.PROJECT_INVITATION,
                    "Você foi adicionado a um projeto",
                    "Você agora faz parte do projeto \"" + project.getName() + "\".",
                    "PROJECT",
                    project.getId()
                )));
        }

        return ProjectMemberResponse.from(saved);
    }

    @Transactional
    public ProjectMemberResponse updateRole(UUID orgId, UUID projectId, UUID targetUserId,
                                            UpdateProjectMemberRoleRequest request, UUID requesterId) {
        getProjectInOrg(orgId, projectId);
        assertProjectManager(projectId, requesterId);

        if (targetUserId.equals(requesterId)) {
            throw new BusinessException("Não é possível alterar seu próprio papel", HttpStatus.BAD_REQUEST);
        }

        ProjectMember target = projectMemberRepository.findByProjectIdAndUserId(projectId, targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Membro não encontrado no projeto"));

        target.setRole(request.role());
        ProjectMember saved = projectMemberRepository.save(target);
        log.info("Papel do membro atualizado: userId={}, projectId={}, role={}",
            targetUserId, projectId, request.role());
        return ProjectMemberResponse.from(saved);
    }

    @Transactional
    public void removeMember(UUID orgId, UUID projectId, UUID targetUserId, UUID requesterId) {
        Project project = getProjectInOrg(orgId, projectId);
        assertProjectManager(projectId, requesterId);

        if (targetUserId.equals(project.getOwnerId())) {
            throw new BusinessException(
                "O proprietário do projeto não pode ser removido", HttpStatus.BAD_REQUEST);
        }

        if (targetUserId.equals(requesterId)) {
            throw new BusinessException(
                "Use a operação 'sair do projeto' para remover a si mesmo", HttpStatus.BAD_REQUEST);
        }

        ProjectMember target = projectMemberRepository.findByProjectIdAndUserId(projectId, targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Membro não encontrado no projeto"));

        projectMemberRepository.delete(target);
        log.info("Membro removido do projeto: userId={}, projectId={}", targetUserId, projectId);
    }

    @Transactional
    public void leaveProject(UUID orgId, UUID projectId, UUID requesterId) {
        Project project = getProjectInOrg(orgId, projectId);

        if (project.isOwner(requesterId)) {
            throw new BusinessException(
                "O proprietário não pode sair do projeto. Transfira o ownership antes.",
                HttpStatus.BAD_REQUEST);
        }

        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, requesterId)
            .orElseThrow(() -> new ResourceNotFoundException("Você não é membro deste projeto"));

        projectMemberRepository.delete(member);
        log.info("Usuário saiu do projeto: userId={}, projectId={}", requesterId, projectId);
    }

    private Project getProjectInOrg(UUID orgId, UUID projectId) {
        Project project = projectRepository.findById(projectId)
            .filter(p -> !p.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Projeto não encontrado"));

        if (!project.getOrganizationId().equals(orgId)) {
            throw new ResourceNotFoundException("Projeto não encontrado na organização");
        }
        return project;
    }

    private void assertProjectMember(UUID projectId, UUID userId) {
        if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw new BusinessException("Acesso negado: você não é membro deste projeto",
                HttpStatus.FORBIDDEN);
        }
    }

    private void assertProjectManager(UUID projectId, UUID userId) {
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
            .orElseThrow(() -> new BusinessException("Acesso negado: você não é membro deste projeto",
                HttpStatus.FORBIDDEN));

        if (!member.canManageProject()) {
            throw new BusinessException("Permissão insuficiente: requer papel MANAGER", HttpStatus.FORBIDDEN);
        }
    }
}
