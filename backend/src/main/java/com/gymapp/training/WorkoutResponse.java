package com.gymapp.training;

import java.util.List;
import java.util.UUID;

public record WorkoutResponse(
        UUID id,
        String name,
        String notes,
        List<WorkoutExerciseResponse> exercises
) {
    public static WorkoutResponse from(Workout workout) {
        return new WorkoutResponse(workout.getId(), workout.getName(), workout.getNotes(),
                workout.getExercises().stream().map(WorkoutExerciseResponse::from).toList());
    }
}
