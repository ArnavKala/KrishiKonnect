package com.krishikonnect.dto;

public record AuthResponse(
        Long id,
        String fullName,
        String email,
        String mobileNumber,
        String message) {
}
