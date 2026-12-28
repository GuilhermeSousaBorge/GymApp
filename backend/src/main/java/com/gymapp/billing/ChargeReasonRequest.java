package com.gymapp.billing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** O motivo de cancelar uma mensalidade ou de desfazer uma baixa. */
public record ChargeReasonRequest(
        @NotBlank(message = "O motivo não pode estar em branco")
        @Size(max = 500, message = "O motivo não pode ter mais que 500 caracteres")
        String reason
) {
}
