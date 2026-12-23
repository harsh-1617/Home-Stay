package com.homestay.repository;

import com.homestay.entity.Property;
import com.homestay.entity.PropertyStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface PropertyRepository extends JpaRepository<Property, UUID>, JpaSpecificationExecutor<Property> {

    Optional<Property> findByIdAndStatus(UUID id, PropertyStatus status);

    boolean existsByIdAndStatus(UUID id, PropertyStatus status);
}
