package com.taskflowpro.nfse.infrastructure.persistence;

import com.taskflowpro.nfse.application.port.out.NfseEmissionRepositoryPort;
import com.taskflowpro.nfse.domain.entity.NfseEmission;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NfseEmissionJpaRepository
        extends JpaRepository<NfseEmission, UUID>, NfseEmissionRepositoryPort {
}
