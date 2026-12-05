package com.krishikonnect.exception;

import org.springframework.http.HttpStatus;

public class AIServiceException extends ApiException {

    public AIServiceException(String errorCode, String message, HttpStatus status) {
        super(errorCode, message, status, null);
    }

    public AIServiceException(String errorCode, String message, HttpStatus status, Throwable cause) {
        super(errorCode, message, status, cause);
    }
}
