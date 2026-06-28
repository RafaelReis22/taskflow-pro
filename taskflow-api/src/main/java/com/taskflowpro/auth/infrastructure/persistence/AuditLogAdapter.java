package com.taskflowpro.auth.infrastructure.persistence;

import com.taskflowpro.auth.application.port.out.AuditLogPort;
import com.taskflowpro.auth.domain.entity.AuditLog;
import com.taskflowpro.auth.domain.enums.AuditAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AuditLogAdapter implements AuditLogPort {

    private final AuditLogJpaRepository jpa;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(UUID userId, AuditAction action, String outcome,
                    String ipAddress, String userAgent, String correlationId,
                    Map<String, Object> details) {
        AuditLog entry = AuditLog.builder()
            .userId(userId)
            .action(action)
            .outcome(outcome)
            .ipAddress(ipAddress)
            .userAgent(userAgent)
            .correlationId(correlationId)
            .details(details != null ? details : Map.of())
            .build();

        jpa.save(entry);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logResourceEvent(UUID userId, AuditAction action, UUID resourceId,
                                  String resourceType, Map<String, Object> details) {
        AuditLog entry = AuditLog.builder()
            .userId(userId)
            .action(action)
            .outcome("SUCCESS")
            .resourceId(resourceId)
            .resourceType(resourceType)
            .details(details != null ? details : Map.of())
            .build();

        jpa.save(entry);
    }
}
