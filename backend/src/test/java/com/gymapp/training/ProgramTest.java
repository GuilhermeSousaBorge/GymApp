package com.gymapp.training;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.error.ConflictException;
import com.gymapp.shared.error.InvalidDataException;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** B22, passo 2: a ficha, que cria os próprios treinos. Sem Spring e sem banco. */
class ProgramTest {

    private static final UUID STUDENT = UUID.randomUUID();
    private static final UUID INSTRUCTOR = UUID.randomUUID();

    private final WorkoutExerciseRequest supino = new WorkoutExerciseRequest(UUID.randomUUID(), 4, "8-12", 90, null);

    @Test
    void nasceAtivaEGuardaQuemCriou() {
        Program program = create("  Hipertrofia ", "Ganhar massa", "Treino A");

        assertThat(program.getId()).isNotNull();
        assertThat(program.getStudentId()).isEqualTo(STUDENT);
        assertThat(program.getCreatedBy()).isEqualTo(INSTRUCTOR);
        assertThat(program.getName()).isEqualTo("Hipertrofia");
        assertThat(program.getGoal()).isEqualTo("Ganhar massa");
        assertThat(program.getStatus()).isEqualTo(ProgramStatus.ACTIVE);
    }

    @Test
    void objetivoVazioViraNulo() {
        assertThat(create("Hipertrofia", " ", "Treino A").getGoal()).isNull();
    }

    @Test
    void aPosicaoDoTreinoSaiDaOrdemDaLista() {
        Program program = create("ABC", null, "Treino C", "Treino A", "Treino B");

        assertThat(program.getWorkouts()).extracting(Workout::getName).containsExactly("Treino C", "Treino A", "Treino B");
        assertThat(program.getWorkouts()).extracting(Workout::getPosition).containsExactly(0, 1, 2);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 7})
    void aceitaDe1A7Treinos(int count) {
        assertThat(withWorkouts(count).getWorkouts()).hasSize(count);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 8})
    void recusaForaDoLimite(int count) {
        assertThatThrownBy(() -> withWorkouts(count))
                .isInstanceOf(InvalidDataException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_WORKOUT_COUNT");
    }

    @Test
    void arquivar() {
        Program program = create("ABC", null, "Treino A");

        program.archive();

        assertThat(program.getStatus()).isEqualTo(ProgramStatus.ARCHIVED);
    }

    @Test
    void arquivarDuasVezesVolta409() {
        Program program = create("ABC", null, "Treino A");
        program.archive();

        assertThatThrownBy(program::archive)
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "PROGRAM_ALREADY_ARCHIVED");
    }

    private Program create(String name, String goal, String... workouts) {
        return Program.create(STUDENT, INSTRUCTOR, new ProgramRequest(name, goal, List.of(workouts).stream().map(this::workout).toList()));
    }

    private Program withWorkouts(int count) {
        return Program.create(STUDENT, INSTRUCTOR, new ProgramRequest("ABC", null, Collections.nCopies(count, workout("Treino A"))));
    }

    private WorkoutRequest workout(String name) {
        return new WorkoutRequest(name, null, List.of(supino));
    }
}
