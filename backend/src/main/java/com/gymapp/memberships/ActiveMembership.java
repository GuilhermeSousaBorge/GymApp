package com.gymapp.memberships;

import com.gymapp.shared.domain.Money;

import java.time.LocalDate;
import java.util.UUID;

/** O que o billing precisa saber de uma matrícula ativa para cobrar. */
public record ActiveMembership(UUID membershipId, Money price, int periodMonths, LocalDate startsOn) {

    static ActiveMembership from(Membership membership) {
        return new ActiveMembership(membership.getId(), membership.getPrice(), membership.getPeriodMonths(), membership.getStartsOn());
    }
}
