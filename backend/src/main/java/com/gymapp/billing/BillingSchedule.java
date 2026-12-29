package com.gymapp.billing;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** O calendário de cobrança de uma matrícula: diz quando vence cada mensalidade. */
public record BillingSchedule(LocalDate startsOn, int periodMonths) {

    /** n começa em 0: a primeira mensalidade vence no dia em que a matrícula começa. */
    public LocalDate dueDate(int n){
        return startsOn.plusMonths((long) n * periodMonths);
    }

    /** Todos os vencimentos, do primeiro até limit (inclusive). Vazio se a matrícula só começa depois. */
    public List<LocalDate> dueDatesUntil(LocalDate limit){
        int n = 0;
        List<LocalDate> dues = new ArrayList<>();
        while (!dueDate(n).isAfter(limit)){
            dues.add(dueDate(n));
            n++;
        }
        return dues;
    }
}
