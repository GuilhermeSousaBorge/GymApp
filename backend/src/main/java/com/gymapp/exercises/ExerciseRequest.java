package com.gymapp.exercises;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** O mesmo corpo para criar e editar. Só nome e grupo muscular são obrigatórios. */
public record ExerciseRequest(
        @NotBlank
        @Size(max = 120)
        String name,
        @NotNull
        MuscleGroup muscleGroup,
        @Size(max = 80)
        String equipment,
        @Size(max = 1000)
        String instructions,
        @Size(max = 500)
        String videoUrl
) {
}
