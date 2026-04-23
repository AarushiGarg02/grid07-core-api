package com.grid07.core_api.exception;

import org.springframework.http.HttpStatus;
import lombok.Getter;

@Getter
public class GuardrailException extends RuntimeException {
    private final HttpStatus status;

    public GuardrailException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }
}