package com.gymapp.people;

import com.gymapp.auth.UserStatus;
import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.domain.Email;

import java.util.UUID;

public record StudentSummaryResponse(UUID id, String name, String email, String cpf, UUID instructorId, UserStatus status) {

    public StudentSummaryResponse(UUID id, String name, Email email, Cpf cpf, UUID instructorId, UserStatus status) {
        this(id, name, email.value(), cpf.formatted(), instructorId, status);
    }
}
