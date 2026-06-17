package com.taskflowpro.drip.application.port.out;

import com.taskflowpro.drip.domain.entity.DripEmailLog;

public interface DripEmailLogRepositoryPort {
    DripEmailLog save(DripEmailLog log);
}
