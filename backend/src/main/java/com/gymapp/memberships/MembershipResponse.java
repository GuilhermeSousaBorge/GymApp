package com.gymapp.memberships;

import java.time.LocalDate;
import java.util.UUID;

/** priceCents e periodMonths são os da matrícula (congelados), e não os do plano de hoje. */
public record MembershipResponse(
        UUID id,
        UUID studentId,
        UUID planId,
        String planName,
        long priceCents,
        int periodMonths,
        MembershipStatus status,
        LocalDate startsOn,
        LocalDate endsOn
) {
    public static MembershipResponse from(Membership membership) {
        return new MembershipResponse(
                membership.getId(),
                membership.getStudentId(),
                membership.getPlan().getId(),
                membership.getPlan().getName(),
                membership.getPrice().cents(),
                membership.getPeriodMonths(),
                membership.getStatus(),
                membership.getStartsOn(),
                membership.getEndsOn()
        );
    }
}
