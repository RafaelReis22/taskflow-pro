package com.taskflowpro.auth.infrastructure.persistence;

import com.taskflowpro.auth.application.port.out.RefreshTokenPort;
import com.taskflowpro.auth.domain.entity.RefreshToken;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class RefreshTokenAdapter implements RefreshTokenPort {

    private final RefreshTokenJpaRepository jpa;

    @Override
    public RefreshToken save(RefreshToken token) {
        return jpa.save(token);
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return jpa.findByTokenHash(tokenHash);
    }

    @Override
    public List<RefreshToken> findAllByFamilyId(UUID familyId) {
        return jpa.findAllByFamilyId(familyId);
    }

    @Override
    public void revokeAllByUserId(UUID userId, String reason) {
        jpa.revokeAllByUserId(userId, reason);
    }

    @Override
    public void deleteExpiredTokens() {
        jpa.deleteExpiredTokens();
    }
}
