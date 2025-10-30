package com.taskflowpro.project.application.dto.request;

import com.taskflowpro.project.domain.enums.ProjectVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateProjectRequest(

    @NotBlank(message = "Nome é obrigatório")
    @Size(min = 2, max = 255, message = "Nome deve ter entre 2 e 255 caracteres")
    String name,

    @NotBlank(message = "Slug é obrigatório")
    @Pattern(regexp = "^[a-z0-9-]{2,100}$",
        message = "Slug deve conter apenas letras minúsculas, números e hífens (2-100 caracteres)")
    String slug,

    @Size(max = 2000, message = "Descrição deve ter no máximo 2000 caracteres")
    String description,

    ProjectVisibility visibility
) {}
