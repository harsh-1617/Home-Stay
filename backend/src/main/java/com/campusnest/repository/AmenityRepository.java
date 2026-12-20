package com.campusnest.repository;

import com.campusnest.entity.Amenity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AmenityRepository extends JpaRepository<Amenity, UUID> {

    Optional<Amenity> findByCode(String code);

    List<Amenity> findAllByOrderByLabelAsc();
}
