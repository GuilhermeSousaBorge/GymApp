package com.gymapp.training;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** reps é texto: precisa caber "8-12", "até a falha" e "30 s". */
public record WorkoutExerciseRequest(
        @NotNull
        UUID exerciseId,
        @NotNull
        @Min(1)
        @Max(20)
        Integer sets,
        @NotBlank
        @Size(max = 30)
        String reps,
        @Min(0)
        @Max(600)
        Integer restSeconds,
        @Size(max = 500)
        String notes
) {
}
