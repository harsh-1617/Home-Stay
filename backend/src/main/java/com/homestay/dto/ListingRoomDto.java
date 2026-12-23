package com.homestay.dto;

import com.homestay.entity.RoomType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ListingRoomDto(
        UUID id,
        String name,
        RoomType roomType,
        int bedsTotal,
        int bedsAvailable,
        BigDecimal monthlyRent,
        BigDecimal deposit,
        boolean furnished,
        boolean attachedBath,
        boolean ac,
        LocalDate availableFrom,
        int minStayMonths
) {
}
