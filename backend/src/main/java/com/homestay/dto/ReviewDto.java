package com.homestay.dto;

import java.time.Instant;
import java.util.UUID;

public record ReviewDto(
        UUID id,
        String studentName,
        int ratingOverall,
        int ratingCleanliness,
        int ratingSafety,
        int ratingValue,
        String title,
        String body,
        String ownerReply,
        Instant repliedAt,
        Instant createdAt
) {
}
