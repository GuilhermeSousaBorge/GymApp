package com.gymapp.training;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record WorkoutRequest(
        @NotBlank
        @Size(max = 60)
        String name,
        @Size(max = 500)
        String notes,
        @NotNull
        List<@NotNull @Valid WorkoutExerciseRequest> exercises
) {
}
