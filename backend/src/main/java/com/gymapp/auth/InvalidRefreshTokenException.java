package com.gymapp.auth;

import com.gymapp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidRefreshTokenException extends BusinessException {
    public InvalidRefreshTokenException() {
        super("Refresh inválido", HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN");
    }
}
