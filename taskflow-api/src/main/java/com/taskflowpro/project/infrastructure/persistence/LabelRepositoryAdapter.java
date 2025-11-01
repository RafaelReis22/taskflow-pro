package com.taskflowpro.project.infrastructure.persistence;

import com.taskflowpro.project.application.port.out.LabelRepositoryPort;
import com.taskflowpro.project.domain.entity.Label;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class LabelRepositoryAdapter implements LabelRepositoryPort {

    private final LabelJpaRepository jpa;

    @Override
    public Label save(Label label) {
        return jpa.save(label);
    }

    @Override
    public Optional<Label> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<Label> findByProjectIdAndId(UUID projectId, UUID labelId) {
        return jpa.findByProjectIdAndId(projectId, labelId);
    }

    @Override
    public List<Label> findAllByProjectId(UUID projectId) {
        return jpa.findAllByProjectId(projectId);
    }

    @Override
    public boolean existsByProjectIdAndNameIgnoreCase(UUID projectId, String name) {
        return jpa.existsByProjectIdAndNameIgnoreCase(projectId, name);
    }

    @Override
    public void delete(Label label) {
        jpa.delete(label);
    }
}
