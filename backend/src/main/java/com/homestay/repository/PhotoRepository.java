package com.homestay.repository;

import com.homestay.entity.Photo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PhotoRepository extends JpaRepository<Photo, UUID> {

    List<Photo> findByProperty_IdInOrderBySortOrderAsc(Collection<UUID> propertyIds);

    List<Photo> findByProperty_IdOrderBySortOrderAsc(UUID propertyId);
}
