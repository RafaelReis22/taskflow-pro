package com.taskflowpro.project.application.dto.request;

import com.taskflowpro.project.domain.enums.ProjectMemberRole;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddProjectMemberRequest(

    @NotNull(message = "ID do usuário é obrigatório")
    UUID userId,

    @NotNull(message = "Papel é obrigatório")
    ProjectMemberRole role
) {}
