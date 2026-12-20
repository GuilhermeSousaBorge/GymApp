package com.gymapp.shared.error;

import org.springframework.http.HttpStatus;

public class NotFoundException extends BusinessException{
    public NotFoundException(String message, String code) {
        super(message, HttpStatus.NOT_FOUND, code);
    }
}
