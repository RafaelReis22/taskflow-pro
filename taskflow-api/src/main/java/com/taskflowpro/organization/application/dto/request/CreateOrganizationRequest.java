package com.taskflowpro.organization.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateOrganizationRequest(

    @NotBlank(message = "Nome é obrigatório")
    @Size(max = 255, message = "Nome deve ter no máximo 255 caracteres")
    String name,

    @NotBlank(message = "Slug é obrigatório")
    @Size(min = 3, max = 100, message = "Slug deve ter entre 3 e 100 caracteres")
    @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
             message = "Slug deve conter apenas letras minúsculas, números e hífens")
    String slug,

    @Size(max = 500, message = "URL do logo deve ter no máximo 500 caracteres")
    String logoUrl,

    @Size(max = 255, message = "Website deve ter no máximo 255 caracteres")
    String website
) {}
