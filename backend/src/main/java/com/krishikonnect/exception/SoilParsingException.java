package com.krishikonnect.exception;

import org.springframework.http.HttpStatus;

/** Thrown when soil values cannot be parsed (PARSING_FAILED) or are out of range (INVALID_SOIL_VALUES). */
public class SoilParsingException extends ApiException {

    public SoilParsingException(String errorCode, String message) {
        super(errorCode, message, HttpStatus.UNPROCESSABLE_ENTITY, null);
    }
}
