package com.taskflowpro.project.application.service;

import com.taskflowpro.project.application.dto.request.LabelRequest;
import com.taskflowpro.project.application.dto.response.LabelResponse;
import com.taskflowpro.project.application.port.out.LabelRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Label;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.entity.ProjectMember;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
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
public class LabelService {

    private final LabelRepositoryPort labelRepository;
    private final ProjectRepositoryPort projectRepository;
    private final ProjectMemberRepositoryPort projectMemberRepository;

    @Transactional(readOnly = true)
    public List<LabelResponse> listLabels(UUID orgId, UUID projectId, UUID requesterId) {
        getProjectInOrg(orgId, projectId);
        assertProjectMember(projectId, requesterId);
        return labelRepository.findAllByProjectId(projectId).stream()
            .map(LabelResponse::from)
            .toList();
    }

    @Transactional
    public LabelResponse createLabel(UUID orgId, UUID projectId, LabelRequest request, UUID requesterId) {
        Project project = getProjectInOrg(orgId, projectId);
        assertProjectManager(projectId, requesterId);

        if (labelRepository.existsByProjectIdAndNameIgnoreCase(projectId, request.name())) {
            throw new BusinessException("Já existe uma label com este nome", HttpStatus.CONFLICT);
        }

        String color = request.color() != null ? request.color() : "#6366f1";

        Label label = Label.builder()
            .project(project)
            .name(request.name())
            .color(color)
            .createdBy(requesterId)
            .build();

        Label saved = labelRepository.save(label);
        log.info("Label criada: id={}, name={}, projectId={}", saved.getId(), saved.getName(), projectId);
        return LabelResponse.from(saved);
    }

    @Transactional
    public LabelResponse updateLabel(UUID orgId, UUID projectId, UUID labelId,
                                     LabelRequest request, UUID requesterId) {
        getProjectInOrg(orgId, projectId);
        assertProjectManager(projectId, requesterId);

        Label label = labelRepository.findByProjectIdAndId(projectId, labelId)
            .orElseThrow(() -> new ResourceNotFoundException("Label não encontrada"));

        if (!label.getName().equalsIgnoreCase(request.name())
            && labelRepository.existsByProjectIdAndNameIgnoreCase(projectId, request.name())) {
            throw new BusinessException("Já existe uma label com este nome", HttpStatus.CONFLICT);
        }

        label.setName(request.name());
        if (request.color() != null) {
            label.setColor(request.color());
        }

        return LabelResponse.from(labelRepository.save(label));
    }

    @Transactional
    public void deleteLabel(UUID orgId, UUID projectId, UUID labelId, UUID requesterId) {
        getProjectInOrg(orgId, projectId);
        assertProjectManager(projectId, requesterId);

        Label label = labelRepository.findByProjectIdAndId(projectId, labelId)
            .orElseThrow(() -> new ResourceNotFoundException("Label não encontrada"));

        labelRepository.delete(label);
        log.info("Label excluída: id={}, projectId={}", labelId, projectId);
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
