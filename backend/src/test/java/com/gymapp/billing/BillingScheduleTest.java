package com.gymapp.billing;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * B17, passo 1: quando vence cada mensalidade. Sem banco e sem Spring.
 *
 * O enésimo vencimento sai sempre do INÍCIO da matrícula, e nunca do vencimento anterior.
 */
class BillingScheduleTest {

    @Test
    void aPrimeiraVenceNoDiaDoInicio() {
        assertThat(new BillingSchedule(LocalDate.of(2027, 1, 9), 3).dueDate(0)).isEqualTo("2027-01-09");
    }

    @ParameterizedTest
    @CsvSource({"1, 2027-02-09", "3, 2027-04-09", "12, 2028-01-09"})
    void aSegundaVenceUmPeriodoDepois(int periodMonths, LocalDate expected) {
        assertThat(new BillingSchedule(LocalDate.of(2027, 1, 9), periodMonths).dueDate(1)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"1, 2027-02-28", "2, 2027-03-31", "3, 2027-04-30", "4, 2027-05-31"})
    void quemComecaNoDia31VoltaParaODia31(int n, LocalDate expected) {
        // somando ao vencimento anterior, 28/02 levaria a 28/03 e o dia 31 se perderia
        assertThat(new BillingSchedule(LocalDate.of(2027, 1, 31), 1).dueDate(n)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"1, 2029-02-28", "4, 2032-02-29"})
    void anualQueComecaEm29DeFevereiro(int n, LocalDate expected) {
        assertThat(new BillingSchedule(LocalDate.of(2028, 2, 29), 12).dueDate(n)).isEqualTo(expected);
    }
}
