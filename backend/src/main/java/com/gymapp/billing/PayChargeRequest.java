package com.gymapp.billing;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record PayChargeRequest(
        @NotNull(message = "Informe a forma de pagamento")
        PaymentMethod method,
        /** opcional: sem data, foi pago hoje */
        LocalDate paidOn
) {
}
