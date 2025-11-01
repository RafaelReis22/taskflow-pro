package com.taskflowpro.project.infrastructure.persistence;

import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.domain.entity.ProjectMember;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProjectMemberRepositoryAdapter implements ProjectMemberRepositoryPort {

    private final ProjectMemberJpaRepository jpa;

    @Override
    public ProjectMember save(ProjectMember member) {
        return jpa.save(member);
    }

    @Override
    public Optional<ProjectMember> findByProjectIdAndUserId(UUID projectId, UUID userId) {
        return jpa.findByProjectIdAndUserId(projectId, userId);
    }

    @Override
    public List<ProjectMember> findAllByProjectId(UUID projectId) {
        return jpa.findAllByProjectId(projectId);
    }

    @Override
    public List<ProjectMember> findAllByUserId(UUID userId) {
        return jpa.findAllByUserId(userId);
    }

    @Override
    public boolean existsByProjectIdAndUserId(UUID projectId, UUID userId) {
        return jpa.existsByProjectIdAndUserId(projectId, userId);
    }

    @Override
    public long countByProjectId(UUID projectId) {
        return jpa.countByProjectId(projectId);
    }

    @Override
    public void delete(ProjectMember member) {
        jpa.delete(member);
    }
}
