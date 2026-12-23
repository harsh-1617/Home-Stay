package com.homestay.controller;

import com.homestay.dto.AmenityDto;
import com.homestay.dto.CollegeDto;
import com.homestay.dto.LocalityDto;
import com.homestay.service.ReferenceDataService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReferenceDataController {

    private final ReferenceDataService referenceDataService;

    public ReferenceDataController(ReferenceDataService referenceDataService) {
        this.referenceDataService = referenceDataService;
    }

    @GetMapping("/localities")
    public List<LocalityDto> localities() {
        return referenceDataService.listLocalities();
    }

    @GetMapping("/colleges")
    public List<CollegeDto> colleges() {
        return referenceDataService.listColleges();
    }

    @GetMapping("/amenities")
    public List<AmenityDto> amenities() {
        return referenceDataService.listAmenities();
    }
}
