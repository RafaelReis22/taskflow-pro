package com.taskflowpro.project.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LabelRequest(

    @NotBlank(message = "Nome da label é obrigatório")
    @Size(min = 1, max = 50, message = "Nome deve ter entre 1 e 50 caracteres")
    String name,

    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Cor deve ser um hexadecimal válido (ex: #6366f1)")
    String color
) {}
