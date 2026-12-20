package com.campusnest.dto;

import java.util.UUID;

public record CollegeDto(UUID id, String name, double lat, double lng) {
}
