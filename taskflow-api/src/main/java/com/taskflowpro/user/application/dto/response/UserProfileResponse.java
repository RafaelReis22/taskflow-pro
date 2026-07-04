package com.taskflowpro.user.application.dto.response;

import com.taskflowpro.user.domain.entity.User;

import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(
    UUID id,
    String email,
    String firstName,
    String lastName,
    String avatarUrl,
    boolean mfaEnabled,
    Instant createdAt,
    String role
) {
    public static UserProfileResponse from(User user) {
        // O banco guarda a storage key (não é uma URL pública) — expõe o
        // endpoint que efetivamente serve os bytes da imagem.
        String avatarUrl = user.getAvatarUrl() != null && !user.getAvatarUrl().isBlank()
            ? "/api/v1/users/" + user.getId() + "/avatar"
            : null;
        return new UserProfileResponse(
            user.getId(),
            user.getEmail(),
            user.getFirstName(),
            user.getLastName(),
            avatarUrl,
            user.isMfaEnabled(),
            user.getCreatedAt(),
            user.getRole()
        );
    }
}
