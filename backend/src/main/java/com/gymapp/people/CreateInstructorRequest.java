package com.gymapp.people;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateInstructorRequest(
        @NotBlank(message = "Informe o nome")
        @Size(min = 3, max = 120, message = "O nome deve ter entre 3 e 120 caracteres")
        String name,
        @NotBlank(message = "Informe o email") String email
) {
}
