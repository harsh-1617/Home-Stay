package com.campusnest.dto;

import java.util.UUID;

public record LocalityDto(UUID id, String name, double lat, double lng) {
}
