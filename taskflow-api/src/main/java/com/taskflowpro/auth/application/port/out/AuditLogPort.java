package com.taskflowpro.auth.application.port.out;

import com.taskflowpro.auth.domain.enums.AuditAction;

import java.util.UUID;

public interface AuditLogPort {

    void log(UUID userId, AuditAction action, String outcome,
             String ipAddress, String userAgent, String correlationId,
             java.util.Map<String, Object> details);

    /** Registra um evento associado a um recurso (projeto, tarefa etc.) —
     * é o que alimenta o feed de "Atividade recente". */
    void logResourceEvent(UUID userId, AuditAction action, UUID resourceId,
                           String resourceType, java.util.Map<String, Object> details);

    default void logSuccess(UUID userId, AuditAction action,
                            String ipAddress, String correlationId) {
        log(userId, action, "SUCCESS", ipAddress, null, correlationId, java.util.Map.of());
    }

    default void logFailure(UUID userId, AuditAction action,
                            String ipAddress, String correlationId, String reason) {
        log(userId, action, "FAILURE", ipAddress, null, correlationId,
            java.util.Map.of("reason", reason));
    }
}
