package com.gymapp.billing;

import java.time.LocalDate;

/** O calendário de cobrança de uma matrícula: diz quando vence cada mensalidade. */
public record BillingSchedule(LocalDate startsOn, int periodMonths) {

    /** n começa em 0: a primeira mensalidade vence no dia em que a matrícula começa. */
    public LocalDate dueDate(int n){
        throw new UnsupportedOperationException("B17, passo 1");
    }
}
