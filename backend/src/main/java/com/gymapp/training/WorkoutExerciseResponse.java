package com.gymapp.training;

import java.util.UUID;

public record WorkoutExerciseResponse(
        UUID id,
        UUID exerciseId,
        int sets,
        String reps,
        Integer restSeconds,
        String notes
) {
    public static WorkoutExerciseResponse from(WorkoutExercise exercise) {
        return new WorkoutExerciseResponse(exercise.getId(), exercise.getExerciseId(), exercise.getSets(),
                exercise.getReps(), exercise.getRestSeconds(), exercise.getNotes());
    }
}
