package com.gymapp.training;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Uma divisão da ficha: Treino A, Treino B... Só existe dentro de um Program. */
@Entity
@Table(name = "workouts")
public class Workout {

    static final int MAX_EXERCISES = 20;

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id")
    private Program program;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false)
    private int position;

    // mappedBy: quem guarda a chave estrangeira é o campo "workout" do WorkoutExercise
    @OneToMany(mappedBy = "workout", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<WorkoutExercise> exercises = new ArrayList<>();

    protected Workout() {
    }

    /** position é o lugar deste treino na ficha, a partir do zero. */
    Workout(Program program, int position, WorkoutRequest request) {
        throw new UnsupportedOperationException("B22, passo 1");
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getNotes() {
        return notes;
    }

    public int getPosition() {
        return position;
    }

    /** Só para leitura: quem muda a lista é a própria entidade. */
    public List<WorkoutExercise> getExercises() {
        return Collections.unmodifiableList(exercises);
    }

    static String trimToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
