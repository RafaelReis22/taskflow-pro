package com.taskflowpro.organization.application.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateOrganizationRequest(

    @Size(max = 255, message = "Nome deve ter no máximo 255 caracteres")
    String name,

    @Size(max = 500, message = "URL do logo deve ter no máximo 500 caracteres")
    String logoUrl,

    @Size(max = 255, message = "Website deve ter no máximo 255 caracteres")
    String website
) {}
