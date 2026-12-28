package com.gymapp.memberships;

import java.time.LocalDate;
import java.util.UUID;

public record MembershipCancelled(
        UUID membershipId,
        LocalDate cancelledDate
) {
}
