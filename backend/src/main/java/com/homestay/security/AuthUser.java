package com.homestay.security;

import com.homestay.entity.Role;

import java.util.UUID;

public record AuthUser(UUID id, Role role) {
}
