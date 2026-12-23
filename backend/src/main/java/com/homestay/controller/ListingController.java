package com.homestay.controller;

import com.homestay.dto.ListingCardResponse;
import com.homestay.dto.ListingDetailResponse;
import com.homestay.dto.ListingQuery;
import com.homestay.dto.PageResponse;
import com.homestay.dto.ReviewDto;
import com.homestay.service.ListingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/listings")
public class ListingController {

    private final ListingService listingService;

    public ListingController(ListingService listingService) {
        this.listingService = listingService;
    }

    @GetMapping
    public PageResponse<ListingCardResponse> search(@Valid ListingQuery query) {
        return listingService.search(query);
    }

    @GetMapping("/{id}")
    public ListingDetailResponse detail(@PathVariable UUID id) {
        return listingService.getListing(id);
    }

    @GetMapping("/{id}/reviews")
    public PageResponse<ReviewDto> reviews(@PathVariable UUID id,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return listingService.listReviews(id, page, size);
    }
}
