package com.gymapp.memberships;

import java.util.UUID;

public record PlanResponse(
        UUID id,
        String name,
        long priceCents,
        int periodMonths,
        boolean active
) {
    public static PlanResponse from(Plan plan) {
        return new PlanResponse(plan.getId(), plan.getName(), plan.getPrice().cents(), plan.getPeriodMonths(), plan.isActive());
    }
}
