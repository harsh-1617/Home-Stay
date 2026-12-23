package com.homestay.repository;

import com.homestay.entity.Review;
import com.homestay.entity.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {

    Page<Review> findByProperty_IdAndStatus(UUID propertyId, ReviewStatus status, Pageable pageable);
}
