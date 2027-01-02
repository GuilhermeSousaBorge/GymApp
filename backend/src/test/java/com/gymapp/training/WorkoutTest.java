package com.gymapp.training;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.error.InvalidDataException;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** B22, passo 1: um treino, com os exercícios na ordem em que vieram. Sem Spring e sem banco. */
class WorkoutTest {

    private final WorkoutExerciseRequest supino = new WorkoutExerciseRequest(UUID.randomUUID(), 4, "8-12", 90, null);
    private final WorkoutExerciseRequest prancha = new WorkoutExerciseRequest(UUID.randomUUID(), 3, "30 s", null, null);

    @Test
    void nasceComIdNomeEPosicao() {
        Workout workout = workout(new WorkoutRequest("  Treino B ", "Aquecer antes", List.of(supino)), 1);

        assertThat(workout.getId()).isNotNull();
        assertThat(workout.getName()).isEqualTo("Treino B");
        assertThat(workout.getNotes()).isEqualTo("Aquecer antes");
        assertThat(workout.getPosition()).isEqualTo(1);
    }

    @Test
    void observacaoVaziaViraNulo() {
        assertThat(workout(new WorkoutRequest("Treino A", "  ", List.of(supino)), 0).getNotes()).isNull();
    }

    @Test
    void aPosicaoDoExercicioSaiDaOrdemDaLista() {
        Workout workout = workout(new WorkoutRequest("Treino A", null, List.of(supino, prancha)), 0);

        assertThat(workout.getExercises()).extracting(WorkoutExercise::getExerciseId)
                .containsExactly(supino.exerciseId(), prancha.exerciseId());
        assertThat(workout.getExercises()).extracting(WorkoutExercise::getPosition).containsExactly(0, 1);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 20})
    void aceitaDe1A20Exercicios(int count) {
        assertThat(workout(withExercises(count), 0).getExercises()).hasSize(count);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 21})
    void recusaForaDoLimite(int count) {
        assertThatThrownBy(() -> workout(withExercises(count), 0))
                .isInstanceOf(InvalidDataException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_EXERCISE_COUNT");
    }

    private WorkoutRequest withExercises(int count) {
        return new WorkoutRequest("Treino A", null, Collections.nCopies(count, supino));
    }

    private Workout workout(WorkoutRequest request, int position) {
        return new Workout(null, position, request);
    }
}
