package com.taskflowpro.organization.infrastructure.persistence;

import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationMemberJpaRepository extends JpaRepository<OrganizationMember, UUID> {

    @Query("SELECT m FROM OrganizationMember m JOIN FETCH m.user "
         + "WHERE m.organization.id = :orgId AND m.user.id = :userId")
    Optional<OrganizationMember> findByOrganizationIdAndUserId(
        @Param("orgId") UUID organizationId, @Param("userId") UUID userId);

    @Query("SELECT m FROM OrganizationMember m JOIN FETCH m.user WHERE m.organization.id = :orgId")
    List<OrganizationMember> findAllByOrganizationId(@Param("orgId") UUID organizationId);

    // Sem ORDER BY, a ordem de retorno não é garantida entre chamadas — o
    // frontend usa o primeiro item como "organização atual" (não existe
    // seletor de organização ainda), então uma ordem instável fazia o app
    // trocar sozinho de organização entre recarregamentos de página.
    @Query("SELECT m FROM OrganizationMember m JOIN FETCH m.organization "
         + "WHERE m.user.id = :userId ORDER BY m.joinedAt ASC")
    List<OrganizationMember> findAllByUserId(@Param("userId") UUID userId);

    boolean existsByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    int countByOrganizationId(UUID organizationId);

    @Modifying
    @Query("UPDATE OrganizationMember m SET m.role = :role WHERE m.organization.id = :orgId AND m.user.id = :userId")
    void updateRole(@Param("orgId") UUID organizationId, @Param("userId") UUID userId,
                    @Param("role") OrganizationMemberRole role);
}
