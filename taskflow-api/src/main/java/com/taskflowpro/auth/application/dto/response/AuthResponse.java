package com.taskflowpro.auth.application.dto.response;

import java.util.UUID;

public record AuthResponse(
    UUID id,
    String firstName,
    String lastName,
    String email,
    String role,
    boolean emailVerified
) {}
