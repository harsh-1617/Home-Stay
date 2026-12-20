package com.campusnest.service;

import com.campusnest.dto.AmenityDto;
import com.campusnest.dto.CollegeDto;
import com.campusnest.dto.LocalityDto;
import com.campusnest.repository.AmenityRepository;
import com.campusnest.repository.CollegeRepository;
import com.campusnest.repository.LocalityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReferenceDataService {

    private final LocalityRepository localityRepository;
    private final CollegeRepository collegeRepository;
    private final AmenityRepository amenityRepository;

    public ReferenceDataService(LocalityRepository localityRepository,
                                CollegeRepository collegeRepository,
                                AmenityRepository amenityRepository) {
        this.localityRepository = localityRepository;
        this.collegeRepository = collegeRepository;
        this.amenityRepository = amenityRepository;
    }

    @Transactional(readOnly = true)
    public List<LocalityDto> listLocalities() {
        return localityRepository.findAllByOrderByNameAsc().stream()
                .map(locality -> new LocalityDto(
                        locality.getId(), locality.getName(), locality.getLat(), locality.getLng()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CollegeDto> listColleges() {
        return collegeRepository.findAllByOrderByNameAsc().stream()
                .map(college -> new CollegeDto(
                        college.getId(), college.getName(), college.getLat(), college.getLng()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AmenityDto> listAmenities() {
        return amenityRepository.findAllByOrderByLabelAsc().stream()
                .map(amenity -> new AmenityDto(amenity.getId(), amenity.getCode(), amenity.getLabel()))
                .toList();
    }
}
