package com.campusnest.controller;

import com.campusnest.dto.AmenityDto;
import com.campusnest.dto.CollegeDto;
import com.campusnest.dto.LocalityDto;
import com.campusnest.service.ReferenceDataService;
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
