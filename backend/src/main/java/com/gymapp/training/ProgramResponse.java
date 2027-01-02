package com.gymapp.training;

import java.util.List;
import java.util.UUID;

/** createdBy é o id do usuário que montou a ficha: o instrutor, o admin ou o próprio aluno. */
public record ProgramResponse(
        UUID id,
        UUID studentId,
        UUID createdBy,
        String name,
        String goal,
        ProgramStatus status,
        List<WorkoutResponse> workouts
) {
    public static ProgramResponse from(Program program) {
        return new ProgramResponse(program.getId(), program.getStudentId(), program.getCreatedBy(), program.getName(),
                program.getGoal(), program.getStatus(),
                program.getWorkouts().stream().map(WorkoutResponse::from).toList());
    }
}
