package com.homestay.dto;

import java.util.UUID;

public record ListingPhotoDto(
        UUID id,
        String url,
        String thumbUrl,
        String caption,
        boolean cover
) {
}
