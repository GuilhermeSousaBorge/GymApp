package com.gymapp.auth;

import com.gymapp.shared.domain.Email;

public record PasswordTokenIssued(String name, Email email, PasswordTokenPurpose purpose, String rawToken) {
}
