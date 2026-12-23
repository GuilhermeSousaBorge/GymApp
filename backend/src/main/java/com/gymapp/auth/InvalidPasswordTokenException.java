package com.gymapp.auth;

import com.gymapp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidPasswordTokenException extends BusinessException {
    public InvalidPasswordTokenException() {
        super("Link inválido ou vencido", HttpStatus.BAD_REQUEST, "INVALID_PASSWORD_TOKEN");
    }
}
