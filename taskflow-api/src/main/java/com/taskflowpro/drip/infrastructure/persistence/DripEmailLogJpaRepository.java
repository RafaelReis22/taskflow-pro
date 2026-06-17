package com.taskflowpro.drip.infrastructure.persistence;

import com.taskflowpro.drip.application.port.out.DripEmailLogRepositoryPort;
import com.taskflowpro.drip.domain.entity.DripEmailLog;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DripEmailLogJpaRepository
        extends JpaRepository<DripEmailLog, UUID>, DripEmailLogRepositoryPort {
    boolean existsByUserIdAndEmailType(UUID userId, String emailType);
}
