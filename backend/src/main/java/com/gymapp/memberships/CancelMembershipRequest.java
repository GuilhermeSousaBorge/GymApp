package com.gymapp.memberships;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelMembershipRequest(
        @NotBlank(message = "O motivo não pode estar em branco")
        @Size(max = 500, message = "O motivo não pode ter mais que 500 caracteres")
        String reason
) {
}
