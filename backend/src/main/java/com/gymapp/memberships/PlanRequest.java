package com.gymapp.memberships;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PlanRequest(
        @NotBlank
        @Size(max = 80)
        String name,
        @NotNull
        Long priceCents,
        @NotNull
        Integer periodMonths) {
}
