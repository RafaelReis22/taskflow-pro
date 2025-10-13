package com.taskflowpro.organization.infrastructure.persistence;

import com.taskflowpro.organization.domain.entity.Invitation;
import com.taskflowpro.organization.domain.enums.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvitationJpaRepository extends JpaRepository<Invitation, UUID> {

    Optional<Invitation> findByTokenHash(String tokenHash);

    @Query("SELECT i FROM Invitation i WHERE i.emailNormalized = :email "
         + "AND i.organization.id = :orgId AND i.status = 'PENDING' AND i.expiresAt > :now")
    Optional<Invitation> findPendingByEmailAndOrganization(
        @Param("email") String emailNormalized,
        @Param("orgId") UUID organizationId,
        @Param("now") Instant now);

    List<Invitation> findAllByOrganizationId(UUID organizationId);

    List<Invitation> findAllByOrganizationIdAndStatus(UUID organizationId, InvitationStatus status);

    @Modifying
    @Query("UPDATE Invitation i SET i.status = 'EXPIRED' "
         + "WHERE i.status = 'PENDING' AND i.expiresAt < :now")
    void expireStaleInvitations(@Param("now") Instant now);
}
