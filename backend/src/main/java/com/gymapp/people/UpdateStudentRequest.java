package com.gymapp.people;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateStudentRequest(
        @NotBlank(message = "O nome não pode ser vazio")
        @Size(min = 3, max = 120, message = "O nome deve conter de 3 a 120 caracteres")
        String name,
        LocalDate birthDate,
        String phone,
        String healthNotes
) {
}
