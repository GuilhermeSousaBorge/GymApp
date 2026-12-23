package com.gymapp.people;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.error.InvalidDataException;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;

/**
 * Entidade Student (sem Spring, sem banco).
 *
 * Contrato:
 * - fábrica Student.register(userId, cpf, birthDate, phone, healthNotes)
 * - id UUID gerado no construtor (igual ao User)
 * - userId e cpf são obrigatórios; o resto é opcional
 * - birthDate não pode ser no futuro (code INVALID_BIRTH_DATE)
 * - phone e healthNotes em branco viram null (não guardar "" no banco)
 * - nasce sem instrutor (instructorId null)
 *
 * Parte 3 (mudanças, sem setters: métodos com nome de regra):
 * - updateProfile(birthDate, phone, healthNotes): mesmas regras do cadastro
 * - assignInstructor(instructorId): liga ao instrutor; null desliga
 */
class StudentTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final Cpf CPF = new Cpf("529.982.247-25");

    @Test
    void registraComTodosOsDados() {
        Student student = Student.register(USER_ID, CPF, LocalDate.of(1995, 3, 10), "11999998888", "Asma leve");

        assertThat(student.getId()).isNotNull();
        assertThat(student.getUserId()).isEqualTo(USER_ID);
        assertThat(student.getCpf()).isEqualTo(CPF);
        assertThat(student.getBirthDate()).isEqualTo(LocalDate.of(1995, 3, 10));
        assertThat(student.getPhone()).isEqualTo("11999998888");
        assertThat(student.getHealthNotes()).isEqualTo("Asma leve");
        assertThat(student.getInstructorId()).isNull();
    }

    @Test
    void camposOpcionaisPodemSerNulos() {
        Student student = Student.register(USER_ID, CPF, null, null, null);

        assertThat(student.getBirthDate()).isNull();
        assertThat(student.getPhone()).isNull();
        assertThat(student.getHealthNotes()).isNull();
    }

    @Test
    void textoEmBrancoViraNull() {
        Student student = Student.register(USER_ID, CPF, null, "   ", "");

        assertThat(student.getPhone()).isNull();
        assertThat(student.getHealthNotes()).isNull();
    }

    @Test
    void cadaAlunoGanhaUmIdDiferente() {
        Student a = Student.register(USER_ID, CPF, null, null, null);
        Student b = Student.register(UUID.randomUUID(), new Cpf("111.444.777-35"), null, null, null);

        assertThat(a.getId()).isNotEqualTo(b.getId());
    }

    @Test
    void semUserIdNaoRegistra() {
        assertThatThrownBy(() -> Student.register(null, CPF, null, null, null))
                .isInstanceOf(InvalidDataException.class);
    }

    @Test
    void semCpfNaoRegistra() {
        assertThatThrownBy(() -> Student.register(USER_ID, null, null, null, null))
                .isInstanceOf(InvalidDataException.class)
                .extracting("code").isEqualTo("INVALID_CPF");
    }

    @Test
    void nascimentoNoFuturoNaoRegistra() {
        assertThatThrownBy(() -> Student.register(USER_ID, CPF, LocalDate.now().plusDays(1), null, null))
                .isInstanceOf(InvalidDataException.class)
                .extracting("code").isEqualTo("INVALID_BIRTH_DATE");
    }

    // ------------------------------------------------------------------ parte 3

    @Test
    void atualizaPerfil() {
        Student student = Student.register(USER_ID, CPF, null, null, null);

        student.updateProfile(LocalDate.of(2000, 1, 2), "11988887777", "Joelho operado");

        assertThat(student.getBirthDate()).isEqualTo(LocalDate.of(2000, 1, 2));
        assertThat(student.getPhone()).isEqualTo("11988887777");
        assertThat(student.getHealthNotes()).isEqualTo("Joelho operado");
    }

    @Test
    void atualizarPerfilComBrancoLimpaOsCampos() {
        Student student = Student.register(USER_ID, CPF, LocalDate.of(1995, 3, 10), "11999998888", "Asma");

        student.updateProfile(null, "", "  ");

        assertThat(student.getBirthDate()).isNull();
        assertThat(student.getPhone()).isNull();
        assertThat(student.getHealthNotes()).isNull();
    }

    @Test
    void atualizarComNascimentoNoFuturoFalhaENaoMudaNada() {
        Student student = Student.register(USER_ID, CPF, LocalDate.of(1995, 3, 10), "11999998888", null);

        assertThatThrownBy(() -> student.updateProfile(LocalDate.now().plusDays(1), "000", null))
                .isInstanceOf(InvalidDataException.class)
                .extracting("code").isEqualTo("INVALID_BIRTH_DATE");
        assertThat(student.getBirthDate()).isEqualTo(LocalDate.of(1995, 3, 10));
        assertThat(student.getPhone()).isEqualTo("11999998888");
    }

    @Test
    void atribuiEDesatribuiInstrutor() {
        Student student = Student.register(USER_ID, CPF, null, null, null);
        UUID instructor = UUID.randomUUID();

        student.assignInstructor(instructor);
        assertThat(student.getInstructorId()).isEqualTo(instructor);

        student.assignInstructor(null);
        assertThat(student.getInstructorId()).isNull();
    }
}
