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
    Instant createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
            user.getId(),
            user.getEmail(),
            user.getFirstName(),
            user.getLastName(),
            user.getAvatarUrl(),
            user.isMfaEnabled(),
            user.getCreatedAt()
        );
    }
}
