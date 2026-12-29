package com.gymapp.billing;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/** B19, passo 1: todos os vencimentos até uma data. Sem banco e sem Spring. */
class BillingScheduleUntilTest {

    private final BillingSchedule monthly = new BillingSchedule(LocalDate.of(2027, 1, 31), 1);

    @Test
    void listaTodosAteOLimite() {
        // contando sempre do início: março volta para o dia 31
        assertThat(monthly.dueDatesUntil(LocalDate.of(2027, 4, 10)))
                .containsExactly(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 31));
    }

    @Test
    void oProprioLimiteEntra() {
        assertThat(monthly.dueDatesUntil(LocalDate.of(2027, 2, 28))).hasSize(2);
        assertThat(monthly.dueDatesUntil(LocalDate.of(2027, 2, 27))).hasSize(1);
    }

    @Test
    void matriculaQueAindaNaoComecouNaoTemVencimento() {
        assertThat(monthly.dueDatesUntil(LocalDate.of(2027, 1, 30))).isEmpty();
    }

    @Test
    void trimestralPulaDeTresEmTres() {
        assertThat(new BillingSchedule(LocalDate.of(2027, 1, 9), 3).dueDatesUntil(LocalDate.of(2027, 7, 9)))
                .containsExactly(LocalDate.of(2027, 1, 9), LocalDate.of(2027, 4, 9), LocalDate.of(2027, 7, 9));
    }
}
