package com.taskflowpro.organization.application.port.out;

import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationMemberRepositoryPort {

    OrganizationMember save(OrganizationMember member);

    Optional<OrganizationMember> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    List<OrganizationMember> findAllByOrganizationId(UUID organizationId);

    List<OrganizationMember> findAllByUserId(UUID userId);

    boolean existsByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    int countByOrganizationId(UUID organizationId);

    void delete(OrganizationMember member);

    void updateRole(UUID organizationId, UUID userId, OrganizationMemberRole newRole);
}
