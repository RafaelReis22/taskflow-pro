package com.taskflowpro.auth.application.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

    @NotBlank(message = "Nome obrigatório")
    @Size(min = 2, max = 100, message = "Nome deve ter entre 2 e 100 caracteres")
    String firstName,

    @NotBlank(message = "Sobrenome obrigatório")
    @Size(min = 2, max = 100, message = "Sobrenome deve ter entre 2 e 100 caracteres")
    String lastName,

    @NotBlank(message = "E-mail obrigatório")
    @Email(message = "E-mail inválido")
    @Size(max = 255, message = "E-mail muito longo")
    String email,

    @NotBlank(message = "Senha obrigatória")
    @Size(min = 8, max = 128, message = "Senha deve ter entre 8 e 128 caracteres")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
        message = "Senha deve conter maiúscula, minúscula, número e caractere especial"
    )
    String password
) {}
