package com.taskflowpro.organization.infrastructure.persistence;

import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class OrganizationMemberAdapter implements OrganizationMemberRepositoryPort {

    private final OrganizationMemberJpaRepository jpa;

    @Override
    public OrganizationMember save(OrganizationMember member) {
        return jpa.save(member);
    }

    @Override
    public Optional<OrganizationMember> findByOrganizationIdAndUserId(UUID organizationId, UUID userId) {
        return jpa.findByOrganizationIdAndUserId(organizationId, userId);
    }

    @Override
    public List<OrganizationMember> findAllByOrganizationId(UUID organizationId) {
        return jpa.findAllByOrganizationId(organizationId);
    }

    @Override
    public List<OrganizationMember> findAllByUserId(UUID userId) {
        return jpa.findAllByUserId(userId);
    }

    @Override
    public boolean existsByOrganizationIdAndUserId(UUID organizationId, UUID userId) {
        return jpa.existsByOrganizationIdAndUserId(organizationId, userId);
    }

    @Override
    public int countByOrganizationId(UUID organizationId) {
        return jpa.countByOrganizationId(organizationId);
    }

    @Override
    public void delete(OrganizationMember member) {
        jpa.delete(member);
    }

    @Override
    @Transactional
    public void updateRole(UUID organizationId, UUID userId, OrganizationMemberRole newRole) {
        jpa.updateRole(organizationId, userId, newRole);
    }
}
