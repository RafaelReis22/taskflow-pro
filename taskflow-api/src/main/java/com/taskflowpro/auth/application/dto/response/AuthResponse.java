package com.taskflowpro.auth.application.dto.response;

import java.util.UUID;

// mfaRequired/userId só são preenchidos quando o login para na etapa de
// MFA — nesse caso o restante dos campos vem vazio/default e NENHUM token
// é emitido ainda (só depois de POST /auth/mfa/verify). Nome do campo
// "userId" (não "id") porque é exatamente o que o frontend já espera.
public record AuthResponse(
    UUID id,
    String firstName,
    String lastName,
    String email,
    String role,
    boolean emailVerified,
    boolean mfaRequired,
    UUID userId
) {
    public static AuthResponse of(UUID id, String firstName, String lastName,
            String email, String role, boolean emailVerified) {
        return new AuthResponse(id, firstName, lastName, email, role, emailVerified, false, null);
    }

    public static AuthResponse mfaRequired(UUID userId) {
        return new AuthResponse(null, null, null, null, null, false, true, userId);
    }
}
