package com.gymapp.people;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateStudentRequest(
        @NotBlank(message = "Informe o nome")
        @Size(min = 3, max = 120, message = "O nome deve ter entre 3 e 120 caracteres")
        String name,
        @NotBlank(message = "Informe o email") String email,
        @NotBlank(message = "Informe o cpf") String cpf,
        LocalDate birthDate,
        String phone,
        String healthNotes
) {
}
