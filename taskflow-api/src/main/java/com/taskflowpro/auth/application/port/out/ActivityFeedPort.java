package com.taskflowpro.auth.application.port.out;

import com.taskflowpro.auth.domain.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ActivityFeedPort {
    Page<AuditLog> findByResourceId(UUID resourceId, Pageable pageable);
}
