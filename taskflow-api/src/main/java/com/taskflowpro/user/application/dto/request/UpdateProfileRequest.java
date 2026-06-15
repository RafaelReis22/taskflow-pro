package com.taskflowpro.user.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
    @NotBlank(message = "Nome é obrigatório")
    @Size(max = 100)
    String firstName,

    @NotBlank(message = "Sobrenome é obrigatório")
    @Size(max = 100)
    String lastName
) {}
