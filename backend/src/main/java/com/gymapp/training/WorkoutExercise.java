package com.gymapp.training;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

/** Um exercício do catálogo dentro de um treino, com séries, repetições e descanso. */
@Entity
@Table(name = "workout_exercises")
public class WorkoutExercise {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workout_id")
    private Workout workout;

    // só o id: Exercise é de outro módulo (exercises)
    @Column(nullable = false)
    private UUID exerciseId;

    @Column(nullable = false)
    private int sets;

    @Column(nullable = false, length = 30)
    private String reps;

    private Integer restSeconds;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false)
    private int position;

    protected WorkoutExercise() {
    }

    /** Os limites de cada campo já vêm conferidos pelo @Valid do WorkoutExerciseRequest. */
    WorkoutExercise(Workout workout, int position, WorkoutExerciseRequest request) {
        this.id = UUID.randomUUID();
        this.workout = workout;
        this.position = position;
        this.exerciseId = request.exerciseId();
        this.sets = request.sets();
        this.reps = request.reps().trim();
        this.restSeconds = request.restSeconds();
        this.notes = Workout.trimToNull(request.notes());
    }

    public UUID getId() {
        return id;
    }

    public UUID getExerciseId() {
        return exerciseId;
    }

    public int getSets() {
        return sets;
    }

    public String getReps() {
        return reps;
    }

    public Integer getRestSeconds() {
        return restSeconds;
    }

    public String getNotes() {
        return notes;
    }

    public int getPosition() {
        return position;
    }
}
