package com.homestay.dto;

import com.homestay.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record SignupRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8) String password,
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Size(max = 20) String phone,
        @NotNull Role role,
        @Size(max = 160) String collegeName) {

    public SignupRequest {
        // Normalize before Bean Validation runs so whitespace/casing never trips @Email.
        email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
