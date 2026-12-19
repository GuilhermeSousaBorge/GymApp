package com.gymapp.auth;

import com.gymapp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

public class InactiveUserException extends BusinessException {
    public InactiveUserException(String message, String code) {
        super(message, HttpStatus.CONFLICT, code);
    }
}
