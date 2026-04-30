package com.taskflowpro.project.infrastructure.persistence;

import com.taskflowpro.project.domain.entity.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectMemberJpaRepository extends JpaRepository<ProjectMember, UUID> {

    @Query("SELECT m FROM ProjectMember m JOIN FETCH m.user "
        + "WHERE m.project.id = :projectId AND m.user.id = :userId")
    Optional<ProjectMember> findByProjectIdAndUserId(
        @Param("projectId") UUID projectId, @Param("userId") UUID userId);

    @Query("SELECT m FROM ProjectMember m JOIN FETCH m.user WHERE m.project.id = :projectId")
    List<ProjectMember> findAllByProjectId(@Param("projectId") UUID projectId);

    @Query("SELECT m FROM ProjectMember m JOIN FETCH m.project WHERE m.user.id = :userId")
    List<ProjectMember> findAllByUserId(@Param("userId") UUID userId);

    boolean existsByProjectIdAndUserId(UUID projectId, UUID userId);

    long countByProjectId(UUID projectId);
}
