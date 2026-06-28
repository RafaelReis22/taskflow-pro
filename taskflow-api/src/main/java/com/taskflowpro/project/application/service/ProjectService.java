package com.taskflowpro.project.application.service;

import com.taskflowpro.auth.application.port.out.AuditLogPort;
import com.taskflowpro.auth.domain.enums.AuditAction;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.project.application.dto.request.CreateProjectRequest;
import com.taskflowpro.project.application.dto.request.UpdateProjectRequest;
import com.taskflowpro.project.application.dto.response.ProjectResponse;
import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.entity.ProjectMember;
import com.taskflowpro.project.domain.enums.ProjectMemberRole;
import com.taskflowpro.project.domain.enums.ProjectStatus;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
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
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepositoryPort projectRepository;
    private final ProjectMemberRepositoryPort projectMemberRepository;
    private final OrganizationRepositoryPort organizationRepository;
    private final OrganizationMemberRepositoryPort orgMemberRepository;
    private final UserRepositoryPort userRepository;
    private final AuditLogPort auditLog;

    @Transactional
    public ProjectResponse create(UUID orgId, CreateProjectRequest request, UUID requesterId) {
        Organization org = organizationRepository.findById(orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Organização não encontrada"));

        assertOrgMember(orgId, requesterId);

        if (org.isDeleted()) {
            throw new BusinessException("Organização inativa", HttpStatus.FORBIDDEN);
        }

        long currentProjects = projectRepository.findAllByOrganizationId(orgId).stream()
            .filter(p -> !p.isDeleted())
            .count();
        int maxProjects = org.getMaxProjects();
        if (maxProjects != -1 && currentProjects >= maxProjects) {
            throw new BusinessException(
                "Limite de projetos atingido para o plano atual (" + maxProjects + ")",
                HttpStatus.PAYMENT_REQUIRED
            );
        }

        if (projectRepository.existsByOrganizationIdAndSlug(orgId, request.slug())) {
            throw new BusinessException("Slug já está em uso nesta organização", HttpStatus.CONFLICT);
        }

        User creator = userRepository.findById(requesterId)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        Project project = Project.builder()
            .organizationId(orgId)
            .ownerId(requesterId)
            .name(request.name())
            .slug(request.slug())
            .description(request.description())
            .status(ProjectStatus.ACTIVE)
            .visibility(request.visibility() != null ? request.visibility() : ProjectVisibility.ORGANIZATION)
            .createdBy(requesterId)
            .updatedBy(requesterId)
            .build();

        Project saved = projectRepository.save(project);

        ProjectMember ownerMember = ProjectMember.builder()
            .project(saved)
            .user(creator)
            .role(ProjectMemberRole.MANAGER)
            .addedBy(requesterId)
            .build();

        projectMemberRepository.save(ownerMember);
        log.info("Projeto criado: id={}, slug={}, org={}", saved.getId(), saved.getSlug(), orgId);
        auditLog.logResourceEvent(requesterId, AuditAction.PROJECT_CREATED, saved.getId(), "PROJECT",
            Map.of("name", saved.getName()));
        return ProjectResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ProjectResponse findById(UUID orgId, UUID projectId, UUID requesterId) {
        Project project = getProjectInOrg(orgId, projectId);
        assertProjectAccess(project, requesterId);
        return ProjectResponse.from(project);
    }

    @Transactional(readOnly = true)
    public ProjectResponse findBySlug(UUID orgId, String slug, UUID requesterId) {
        Project project = projectRepository.findByOrganizationIdAndSlug(orgId, slug)
            .filter(p -> !p.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Projeto não encontrado"));
        assertProjectAccess(project, requesterId);
        return ProjectResponse.from(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> findAllByOrganization(UUID orgId, UUID requesterId) {
        assertOrgMember(orgId, requesterId);
        return projectRepository.findAllByOrganizationId(orgId).stream()
            .filter(p -> !p.isDeleted())
            .filter(p -> isVisible(p, requesterId))
            .map(ProjectResponse::from)
            .toList();
    }

    @Transactional
    public ProjectResponse update(UUID orgId, UUID projectId, UpdateProjectRequest request, UUID requesterId) {
        Project project = getProjectInOrg(orgId, projectId);
        assertProjectManager(project, requesterId);

        if (request.name() != null) {
            project.setName(request.name());
        }
        if (request.description() != null) {
            project.setDescription(request.description());
        }
        if (request.visibility() != null) {
            project.setVisibility(request.visibility());
        }
        if (request.coverImageUrl() != null) {
            project.setCoverImageUrl(request.coverImageUrl());
        }
        project.setUpdatedBy(requesterId);

        return ProjectResponse.from(projectRepository.save(project));
    }

    @Transactional
    public void archive(UUID orgId, UUID projectId, UUID requesterId) {
        Project project = getProjectInOrg(orgId, projectId);
        assertProjectManager(project, requesterId);

        if (project.getStatus() == ProjectStatus.ARCHIVED) {
            throw new BusinessException("Projeto já está arquivado", HttpStatus.CONFLICT);
        }

        project.setStatus(ProjectStatus.ARCHIVED);
        project.setUpdatedBy(requesterId);
        projectRepository.save(project);
        log.info("Projeto arquivado: id={}", projectId);
    }

    @Transactional
    public void restore(UUID orgId, UUID projectId, UUID requesterId) {
        Project project = getProjectInOrg(orgId, projectId);
        assertProjectManager(project, requesterId);

        if (project.getStatus() != ProjectStatus.ARCHIVED) {
            throw new BusinessException("Projeto não está arquivado", HttpStatus.CONFLICT);
        }

        project.setStatus(ProjectStatus.ACTIVE);
        project.setUpdatedBy(requesterId);
        projectRepository.save(project);
        log.info("Projeto restaurado: id={}", projectId);
    }

    @Transactional
    public void delete(UUID orgId, UUID projectId, UUID requesterId) {
        Project project = getProjectInOrg(orgId, projectId);

        if (!project.isOwner(requesterId)) {
            throw new BusinessException("Apenas o proprietário pode excluir o projeto", HttpStatus.FORBIDDEN);
        }

        projectRepository.softDelete(projectId, requesterId);
        log.info("Projeto excluído (soft delete): id={}", projectId);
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

    private void assertOrgMember(UUID orgId, UUID userId) {
        if (!orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)) {
            throw new BusinessException("Acesso negado: você não é membro desta organização",
                HttpStatus.FORBIDDEN);
        }
    }

    private void assertProjectAccess(Project project, UUID userId) {
        if (project.getVisibility() == ProjectVisibility.PRIVATE) {
            if (!projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId)) {
                throw new BusinessException("Acesso negado: projeto privado", HttpStatus.FORBIDDEN);
            }
        } else {
            assertOrgMember(project.getOrganizationId(), userId);
        }
    }

    private void assertProjectManager(Project project, UUID userId) {
        ProjectMember member = projectMemberRepository
            .findByProjectIdAndUserId(project.getId(), userId)
            .orElseThrow(() -> new BusinessException("Acesso negado: você não é membro do projeto",
                HttpStatus.FORBIDDEN));

        if (!member.canManageProject()) {
            throw new BusinessException("Permissão insuficiente: requer papel MANAGER", HttpStatus.FORBIDDEN);
        }
    }

    private boolean isVisible(Project project, UUID userId) {
        if (project.getVisibility() == ProjectVisibility.PRIVATE) {
            return projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId);
        }
        return true;
    }
}
