package com.homestay.dto;

import com.homestay.entity.GenderPolicy;
import com.homestay.entity.PropertyType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Public listing detail. Owner email and phone are intentionally not included.
 */
public record ListingDetailResponse(
        UUID id,
        String title,
        String description,
        String addressLine,
        String localityName,
        PropertyType propertyType,
        GenderPolicy genderPolicy,
        String rules,
        BigDecimal avgRating,
        int reviewCount,
        List<ListingPhotoDto> photos,
        List<ListingRoomDto> rooms,
        List<AmenityDto> amenities,
        String ownerDisplayName
) {
}
