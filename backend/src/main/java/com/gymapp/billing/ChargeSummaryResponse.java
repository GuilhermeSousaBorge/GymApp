package com.gymapp.billing;

import com.gymapp.shared.domain.Money;

import java.time.LocalDate;
import java.util.UUID;

/** Uma linha da lista de mensalidades da academia. paidOn e method só vêm na paga. */
public record ChargeSummaryResponse(
        UUID id,
        UUID studentId,
        String studentName,
        long amountCents,
        LocalDate dueDate,
        ChargeStatus status,
        LocalDate paidOn,
        PaymentMethod method
) {
    /** O que a consulta chama: no banco o valor é um Money. */
    public ChargeSummaryResponse(UUID id, UUID studentId, String studentName, Money amount,
                                 LocalDate dueDate, ChargeStatus status, LocalDate paidOn, PaymentMethod method) {
        this(id, studentId, studentName, amount.cents(), dueDate, status, paidOn, method);
    }
}
