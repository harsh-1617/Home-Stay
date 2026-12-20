package com.campusnest.dto;

import com.campusnest.entity.GenderPolicy;
import com.campusnest.entity.PropertyType;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * One card in the search results. Only these fields leave the backend.
 */
public record ListingCardResponse(
        UUID id,
        String title,
        String localityName,
        PropertyType propertyType,
        GenderPolicy genderPolicy,
        BigDecimal rentFrom,
        BigDecimal avgRating,
        int reviewCount,
        int bedsLeft,
        String coverPhotoUrl
) {
}
