package com.taskflowpro.auth.infrastructure.persistence;

import com.taskflowpro.auth.domain.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface RefreshTokenJpaRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findAllByFamilyId(UUID familyId);

    @Modifying
    @Query("""
        UPDATE RefreshToken t SET t.revoked = true,
        t.revokedAt = CURRENT_TIMESTAMP, t.revocationReason = :reason
        WHERE t.user.id = :userId AND t.revoked = false
        """)
    void revokeAllByUserId(@Param("userId") UUID userId, @Param("reason") String reason);

    @Modifying
    @Query("DELETE FROM RefreshToken t WHERE t.expiresAt < CURRENT_TIMESTAMP")
    void deleteExpiredTokens();
}
