package com.taskflowpro.auth.application.service;

import com.taskflowpro.auth.application.port.out.ActivityFeedPort;
import com.taskflowpro.auth.domain.entity.AuditLog;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ActivityFeedService {

    private final ActivityFeedPort activityFeedPort;

    @Transactional(readOnly = true)
    public Page<AuditLog> findByResourceId(UUID resourceId, Pageable pageable) {
        return activityFeedPort.findByResourceId(resourceId, pageable);
    }
}
