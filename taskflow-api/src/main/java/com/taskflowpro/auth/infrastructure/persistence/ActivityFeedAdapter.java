package com.taskflowpro.auth.infrastructure.persistence;

import com.taskflowpro.auth.application.port.out.ActivityFeedPort;
import com.taskflowpro.auth.domain.entity.AuditLog;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class ActivityFeedAdapter implements ActivityFeedPort {

    private final AuditLogJpaRepository jpa;

    @Override
    public Page<AuditLog> findByResourceId(UUID resourceId, Pageable pageable) {
        return jpa.findByResourceIdOrderByCreatedAtDesc(resourceId, pageable);
    }
}
