package com.gymapp.people;

import com.gymapp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

public class CpfAlreadyInUseException extends BusinessException {
    public CpfAlreadyInUseException(String message) {
        super(message, HttpStatus.CONFLICT, "CPF_ALREADY_IN_USE");
    }
}
