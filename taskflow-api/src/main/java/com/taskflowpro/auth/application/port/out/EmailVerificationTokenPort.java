package com.taskflowpro.auth.application.port.out;

import com.taskflowpro.auth.domain.entity.EmailVerificationToken;

import java.util.Optional;
import java.util.UUID;

public interface EmailVerificationTokenPort {

    EmailVerificationToken save(EmailVerificationToken token);

    Optional<EmailVerificationToken> findByTokenHash(String tokenHash);

    void deleteAllByUserId(UUID userId);
}
