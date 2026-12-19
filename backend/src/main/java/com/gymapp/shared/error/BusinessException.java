package com.gymapp.shared.error;

import org.springframework.http.HttpStatus;

public abstract class BusinessException extends RuntimeException{

    private final HttpStatus status;
    private final String code;

    protected BusinessException(String message, HttpStatus status, String code){
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus(){
        return this.status;
    }

    public String getCode(){
        return this.code;
    }
}
