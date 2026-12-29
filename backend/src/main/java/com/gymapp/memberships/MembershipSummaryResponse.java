package com.gymapp.memberships;

import com.gymapp.shared.domain.Money;

import java.time.LocalDate;
import java.util.UUID;

/** Uma linha da lista de matrículas da academia. */
public record MembershipSummaryResponse(
        UUID id,
        UUID studentId,
        String studentName,
        String planName,
        long priceCents,
        int periodMonths,
        MembershipStatus status,
        LocalDate startsOn,
        LocalDate endsOn
) {
    /** O que a consulta chama: no banco o preço é um Money. */
    public MembershipSummaryResponse(UUID id, UUID studentId, String studentName, String planName, Money price,
                                     int periodMonths, MembershipStatus status, LocalDate startsOn, LocalDate endsOn) {
        this(id, studentId, studentName, planName, price.cents(), periodMonths, status, startsOn, endsOn);
    }
}
