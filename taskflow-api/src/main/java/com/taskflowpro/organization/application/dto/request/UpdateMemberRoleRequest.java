package com.taskflowpro.organization.application.dto.request;

import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import jakarta.validation.constraints.NotNull;

public record UpdateMemberRoleRequest(

    @NotNull(message = "Papel é obrigatório")
    OrganizationMemberRole role
) {}
