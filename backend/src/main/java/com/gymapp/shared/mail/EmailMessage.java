package com.gymapp.shared.mail;

import com.gymapp.shared.domain.Email;

public record EmailMessage(Email to, String subject, String body) {
}
