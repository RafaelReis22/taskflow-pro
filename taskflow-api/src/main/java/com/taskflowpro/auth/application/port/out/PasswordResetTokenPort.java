package com.taskflowpro.auth.application.port.out;

import com.taskflowpro.auth.domain.entity.PasswordResetToken;

import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenPort {

    PasswordResetToken save(PasswordResetToken token);

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    void deleteAllByUserId(UUID userId);
}
