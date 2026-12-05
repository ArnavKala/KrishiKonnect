package com.krishikonnect.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank(message = "Full name is required.")
        @Size(max = 120, message = "Full name must be at most 120 characters.")
        String fullName,

        @NotBlank(message = "Email address is required.")
        @Email(message = "Please enter a valid email address.")
        @Size(max = 180, message = "Email must be at most 180 characters.")
        String email,

        @NotBlank(message = "Mobile number is required.")
        @Size(max = 20, message = "Mobile number must be at most 20 characters.")
        String mobileNumber,

        @NotBlank(message = "Password is required.")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters long.")
        String password) {
}
