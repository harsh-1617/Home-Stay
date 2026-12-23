package com.homestay.controller;

import com.homestay.dto.ListingCardResponse;
import com.homestay.dto.ListingQuery;
import com.homestay.dto.PageResponse;
import com.homestay.service.ListingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
