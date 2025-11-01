package com.taskflowpro.project.application.dto.request;

import com.taskflowpro.project.domain.enums.ProjectMemberRole;
import jakarta.validation.constraints.NotNull;

public record UpdateProjectMemberRoleRequest(

    @NotNull(message = "Papel é obrigatório")
    ProjectMemberRole role
) {}
