package com.campusnest.dto;

import com.campusnest.entity.GenderPolicy;
import com.campusnest.entity.RoomType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Query parameters for GET /api/listings. Missing values get safe defaults.
 */
public record ListingQuery(
        UUID locality,

        @DecimalMin(value = "0", message = "minRent must be 0 or more")
        BigDecimal minRent,

        @DecimalMin(value = "0", message = "maxRent must be 0 or more")
        BigDecimal maxRent,

        RoomType roomType,

        GenderPolicy gender,

        @Pattern(regexp = "cheapest|best_rated|newest",
                message = "sort must be one of: cheapest, best_rated, newest")
        String sort,

        @Min(value = 0, message = "page must be 0 or more")
        Integer page,

        @Min(value = 1, message = "size must be at least 1")
        @Max(value = 50, message = "size must be at most 50")
        Integer size
) {
    public static final String DEFAULT_SORT = "newest";
    public static final int DEFAULT_SIZE = 12;

    public ListingQuery {
        if (sort == null || sort.isBlank()) {
            sort = DEFAULT_SORT;
        }
        if (page == null) {
            page = 0;
        }
        if (size == null) {
            size = DEFAULT_SIZE;
        }
    }
}
