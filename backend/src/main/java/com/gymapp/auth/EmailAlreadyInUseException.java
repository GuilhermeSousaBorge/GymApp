package com.gymapp.auth;

import com.gymapp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

public class EmailAlreadyInUseException extends BusinessException {
    public EmailAlreadyInUseException(String message) {
        super(message, HttpStatus.CONFLICT, "EMAIL_ALREADY_IN_USE");
    }
}
