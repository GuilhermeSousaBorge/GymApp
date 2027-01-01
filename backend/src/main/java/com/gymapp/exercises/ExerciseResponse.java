package com.gymapp.exercises;

import java.util.UUID;

public record ExerciseResponse(
        UUID id,
        String name,
        MuscleGroup muscleGroup,
        String equipment,
        String instructions,
        String videoUrl,
        boolean active
) {
    public static ExerciseResponse from(Exercise exercise) {
        return new ExerciseResponse(exercise.getId(), exercise.getName(), exercise.getMuscleGroup(), exercise.getEquipment(),
                exercise.getInstructions(), exercise.getVideoUrl(), exercise.isActive());
    }
}
