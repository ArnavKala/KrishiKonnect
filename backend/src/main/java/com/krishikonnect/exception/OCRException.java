package com.krishikonnect.exception;

import org.springframework.http.HttpStatus;

public class OCRException extends ApiException {

    public OCRException(String errorCode, String message, HttpStatus status) {
        super(errorCode, message, status, null);
    }

    public OCRException(String errorCode, String message, HttpStatus status, Throwable cause) {
        super(errorCode, message, status, cause);
    }
}
