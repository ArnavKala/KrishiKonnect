package com.krishikonnect.exception;

import org.springframework.http.HttpStatus;

public class AuthException extends ApiException {

    public AuthException(String errorCode, String message, HttpStatus status) {
        super(errorCode, message, status, null);
    }
}
