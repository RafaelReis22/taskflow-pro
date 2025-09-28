package com.taskflowpro.auth.infrastructure.persistence;

import com.taskflowpro.auth.application.port.out.EmailVerificationTokenPort;
import com.taskflowpro.auth.domain.entity.EmailVerificationToken;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class EmailVerificationAdapter implements EmailVerificationTokenPort {

    private final EmailVerificationJpaRepository jpa;

    @Override
    public EmailVerificationToken save(EmailVerificationToken token) {
        return jpa.save(token);
    }

    @Override
    public Optional<EmailVerificationToken> findByTokenHash(String tokenHash) {
        return jpa.findByTokenHash(tokenHash);
    }

    @Override
    public void deleteAllByUserId(UUID userId) {
        jpa.deleteAllByUserId(userId);
    }
}
