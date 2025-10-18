package com.taskflowpro.project.application.port.out;

import com.taskflowpro.project.domain.entity.Label;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LabelRepositoryPort {

    Label save(Label label);

    Optional<Label> findById(UUID id);

    Optional<Label> findByProjectIdAndId(UUID projectId, UUID labelId);

    List<Label> findAllByProjectId(UUID projectId);

    boolean existsByProjectIdAndNameIgnoreCase(UUID projectId, String name);

    void delete(Label label);
}
