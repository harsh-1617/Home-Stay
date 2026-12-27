package com.homestay.dto;

import com.homestay.entity.Role;

import java.util.UUID;

public record UserDto(
        UUID id,
        String email,
        String fullName,
        Role role,
        String phone,
        String collegeName,
        boolean ownerVerified) {
}
