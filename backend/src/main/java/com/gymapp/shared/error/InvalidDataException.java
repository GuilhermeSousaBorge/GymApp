package com.gymapp.shared.error;

import org.springframework.http.HttpStatus;

public class InvalidDataException extends BusinessException{
    public InvalidDataException(String message, String code) {
        super(message, HttpStatus.BAD_REQUEST, code);
    }
}
