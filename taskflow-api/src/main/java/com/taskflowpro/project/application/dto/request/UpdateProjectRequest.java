package com.taskflowpro.project.application.dto.request;

import com.taskflowpro.project.domain.enums.ProjectVisibility;
import jakarta.validation.constraints.Size;

public record UpdateProjectRequest(

    @Size(min = 2, max = 255, message = "Nome deve ter entre 2 e 255 caracteres")
    String name,

    @Size(max = 2000, message = "Descrição deve ter no máximo 2000 caracteres")
    String description,

    ProjectVisibility visibility,

    @Size(max = 500, message = "URL da imagem deve ter no máximo 500 caracteres")
    String coverImageUrl
) {}
