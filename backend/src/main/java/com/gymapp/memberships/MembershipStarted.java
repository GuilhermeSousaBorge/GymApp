package com.gymapp.memberships;

import com.gymapp.shared.domain.Money;

import java.time.LocalDate;
import java.util.UUID;

public record MembershipStarted(
        UUID membershipId,
        Money price,
        int period,
        LocalDate startsOn
) {
}
