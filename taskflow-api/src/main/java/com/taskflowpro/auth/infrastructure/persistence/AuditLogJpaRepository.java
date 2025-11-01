package com.taskflowpro.auth.infrastructure.persistence;

import com.taskflowpro.auth.domain.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditLogJpaRepository extends JpaRepository<AuditLog, UUID> {}
