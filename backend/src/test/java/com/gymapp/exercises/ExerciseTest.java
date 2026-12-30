package com.gymapp.exercises;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.error.InvalidDataException;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Regras do Exercise, sem banco. */
class ExerciseTest {

    private static final String VIDEO = "https://www.youtube.com/watch?v=abc";

    @Nested
    class Criar {

        @Test
        void nasceAtivoComOsDados() {
            Exercise exercise = Exercise.create("Supino Reto", MuscleGroup.CHEST, "Barra", "Desça até o peito", VIDEO);

            assertThat(exercise.getId()).isNotNull();
            assertThat(exercise.getName()).isEqualTo("Supino Reto");
            assertThat(exercise.getMuscleGroup()).isEqualTo(MuscleGroup.CHEST);
            assertThat(exercise.getEquipment()).isEqualTo("Barra");
            assertThat(exercise.getInstructions()).isEqualTo("Desça até o peito");
            assertThat(exercise.getVideoUrl()).isEqualTo(VIDEO);
            assertThat(exercise.isActive()).isTrue();
        }

        @Test
        void tiraEspacosDasPontas() {
            Exercise exercise = Exercise.create("  Supino Reto ", MuscleGroup.CHEST, " Barra ", " Desça ", " " + VIDEO + " ");

            assertThat(exercise.getName()).isEqualTo("Supino Reto");
            assertThat(exercise.getEquipment()).isEqualTo("Barra");
            assertThat(exercise.getInstructions()).isEqualTo("Desça");
            assertThat(exercise.getVideoUrl()).isEqualTo(VIDEO);
        }

        /** O formulário manda "" num campo vazio. No banco, "não preenchido" é sempre nulo. */
        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void opcionalVazioViraNulo(String blank) {
            Exercise exercise = Exercise.create("Prancha", MuscleGroup.CORE, blank, blank, blank);

            assertThat(exercise.getEquipment()).isNull();
            assertThat(exercise.getInstructions()).isNull();
            assertThat(exercise.getVideoUrl()).isNull();
        }

        @Test
        void recusaNomeVazioOuGrandeDemais() {
            assertRejected(() -> create(null, MuscleGroup.CHEST, null), "INVALID_EXERCISE_NAME");
            assertRejected(() -> create("   ", MuscleGroup.CHEST, null), "INVALID_EXERCISE_NAME");
            assertRejected(() -> create("a".repeat(121), MuscleGroup.CHEST, null), "INVALID_EXERCISE_NAME");
            assertThat(create("a".repeat(120), MuscleGroup.CHEST, null).getName()).hasSize(120);
        }

        @Test
        void recusaSemGrupoMuscular() {
            assertRejected(() -> create("Supino", null, null), "INVALID_MUSCLE_GROUP");
        }

        /** O link vira um href na tela do aluno: "javascript:..." ali executaria código no navegador dele. */
        @ParameterizedTest
        @ValueSource(strings = {"http://youtube.com/abc", "javascript:alert(1)", "youtube.com/abc", "ftp://x.com/a"})
        void videoSoAceitaHttps(String url) {
            assertRejected(() -> create("Supino", MuscleGroup.CHEST, url), "INVALID_VIDEO_URL");
        }
    }

    @Nested
    class Mudar {

        @Test
        void editarTrocaTudo() {
            Exercise exercise = Exercise.create("Supino", MuscleGroup.CHEST, "Barra", "Desça", VIDEO);

            exercise.update(" Remada ", MuscleGroup.BACK, "Halter", "", null);

            assertThat(exercise.getName()).isEqualTo("Remada");
            assertThat(exercise.getMuscleGroup()).isEqualTo(MuscleGroup.BACK);
            assertThat(exercise.getEquipment()).isEqualTo("Halter");
            assertThat(exercise.getInstructions()).isNull();
            assertThat(exercise.getVideoUrl()).isNull();
        }

        @Test
        void editarComDadoInvalidoNaoMudaNada() {
            Exercise exercise = Exercise.create("Supino", MuscleGroup.CHEST, "Barra", "Desça", VIDEO);

            // só o vídeo, o último campo, está errado: nenhum dos outros pode ter mudado
            assertRejected(() -> exercise.update("Remada", MuscleGroup.BACK, "Halter", "Puxe", "http://x.com"),
                    "INVALID_VIDEO_URL");

            assertThat(exercise.getName()).isEqualTo("Supino");
            assertThat(exercise.getMuscleGroup()).isEqualTo(MuscleGroup.CHEST);
            assertThat(exercise.getEquipment()).isEqualTo("Barra");
            assertThat(exercise.getInstructions()).isEqualTo("Desça");
            assertThat(exercise.getVideoUrl()).isEqualTo(VIDEO);
        }

        @Test
        void editarNaoReativa() {
            Exercise exercise = create("Supino", MuscleGroup.CHEST, null);
            exercise.deactivate();

            exercise.update("Supino Reto", MuscleGroup.CHEST, null, null, null);

            assertThat(exercise.isActive()).isFalse();
        }

        @Test
        void desativarEAtivarPodemRepetir() {
            Exercise exercise = create("Supino", MuscleGroup.CHEST, null);

            exercise.deactivate();
            exercise.deactivate();
            assertThat(exercise.isActive()).isFalse();

            exercise.activate();
            exercise.activate();
            assertThat(exercise.isActive()).isTrue();
        }
    }

    private static Exercise create(String name, MuscleGroup muscleGroup, String videoUrl) {
        return Exercise.create(name, muscleGroup, null, null, videoUrl);
    }

    private static void assertRejected(ThrowingCallable action, String code) {
        assertThatThrownBy(action)
                .isInstanceOf(InvalidDataException.class)
                .hasFieldOrPropertyWithValue("code", code);
    }
}
