package com.taskflowpro.organization.application.dto.request;

import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InviteMemberRequest(

    @NotBlank(message = "E-mail é obrigatório")
    @Email(message = "E-mail inválido")
    String email,

    @NotNull(message = "Papel é obrigatório")
    OrganizationMemberRole role
) {}
