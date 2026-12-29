package com.gymapp.billing;

import java.time.LocalDate;
import java.util.UUID;

/** Uma mensalidade como o próprio aluno vê. */
public record ChargeResponse(
        UUID id,
        long amountCents,
        LocalDate dueDate,
        ChargeStatus status,
        LocalDate paidOn,
        PaymentMethod method
) {
    public static ChargeResponse from(Charge charge) {
        return new ChargeResponse(
                charge.getId(),
                charge.getAmount().cents(),
                charge.getDueDate(),
                charge.getStatus(),
                charge.getPaidOn(),
                charge.getMethod()
        );
    }
}
