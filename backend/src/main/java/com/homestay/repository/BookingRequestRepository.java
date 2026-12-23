package com.homestay.repository;

import com.homestay.entity.BookingRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BookingRequestRepository extends JpaRepository<BookingRequest, UUID> {
}
