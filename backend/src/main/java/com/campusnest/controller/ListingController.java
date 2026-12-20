package com.campusnest.controller;

import com.campusnest.dto.ListingCardResponse;
import com.campusnest.dto.ListingQuery;
import com.campusnest.dto.PageResponse;
import com.campusnest.service.ListingService;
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
