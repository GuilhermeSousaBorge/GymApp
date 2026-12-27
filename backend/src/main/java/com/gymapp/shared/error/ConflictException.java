package com.gymapp.shared.error;

import org.springframework.http.HttpStatus;

/** 409: o pedido é válido, mas não combina com o estado atual dos dados. */
public class ConflictException extends BusinessException{
    public ConflictException(String message, String code) {
        super(message, HttpStatus.CONFLICT, code);
    }
}
