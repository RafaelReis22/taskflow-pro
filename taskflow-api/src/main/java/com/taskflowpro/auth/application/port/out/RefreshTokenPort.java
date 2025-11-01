package com.taskflowpro.auth.application.port.out;

import com.taskflowpro.auth.domain.entity.RefreshToken;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenPort {

    RefreshToken save(RefreshToken token);

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findAllByFamilyId(UUID familyId);

    void revokeAllByUserId(UUID userId, String reason);

    void deleteExpiredTokens();
}
