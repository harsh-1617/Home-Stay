package com.homestay.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The only fields a user may change about themselves.
 * role, email, password and ownerVerified are intentionally absent.
 */
public record UpdateProfileRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Size(max = 20) String phone,
        @Size(max = 160) String collegeName) {
}
