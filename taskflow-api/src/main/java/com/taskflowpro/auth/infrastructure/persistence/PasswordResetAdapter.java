package com.taskflowpro.auth.infrastructure.persistence;

import com.taskflowpro.auth.application.port.out.PasswordResetTokenPort;
import com.taskflowpro.auth.domain.entity.PasswordResetToken;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PasswordResetAdapter implements PasswordResetTokenPort {

    private final PasswordResetJpaRepository jpa;

    @Override
    public PasswordResetToken save(PasswordResetToken token) {
        return jpa.save(token);
    }

    @Override
    public Optional<PasswordResetToken> findByTokenHash(String tokenHash) {
        return jpa.findByTokenHash(tokenHash);
    }

    @Override
    public void deleteAllByUserId(UUID userId) {
        jpa.deleteAllByUserId(userId);
    }
}
