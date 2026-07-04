package com.taskflowpro.user.infrastructure.persistence;

import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class UserRepositoryAdapter implements UserRepositoryPort {

    private final UserJpaRepository jpa;

    @Override
    public User save(User user) {
        return jpa.save(user);
    }

    @Override
    public Optional<User> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpa.findByEmail(email);
    }

    @Override
    public Optional<User> findByEmailNormalized(String emailNormalized) {
        return jpa.findByEmailNormalized(emailNormalized);
    }

    @Override
    public boolean existsByEmailNormalized(String emailNormalized) {
        return jpa.existsByEmailNormalized(emailNormalized);
    }

    @Override
    public Optional<User> findByOauthCode(String oauthCode) {
        return jpa.findByOauthCode(oauthCode);
    }

    @Override
    public long count() {
        return jpa.count();
    }
}
