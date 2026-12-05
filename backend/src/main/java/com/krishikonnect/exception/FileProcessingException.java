package com.krishikonnect.exception;

import org.springframework.http.HttpStatus;

public class FileProcessingException extends ApiException {

    public FileProcessingException(String errorCode, String message, HttpStatus status) {
        super(errorCode, message, status, null);
    }

    public FileProcessingException(String errorCode, String message, HttpStatus status, Throwable cause) {
        super(errorCode, message, status, cause);
    }
}
