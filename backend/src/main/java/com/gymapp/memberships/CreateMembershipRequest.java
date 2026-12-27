package com.gymapp.memberships;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record CreateMembershipRequest(
        @NotNull(message = "Informe o aluno")
        UUID studentId,
        @NotNull(message = "Informe o plano")
        UUID planId,
        /** opcional: sem data, começa hoje */
        LocalDate startsOn) {
}
