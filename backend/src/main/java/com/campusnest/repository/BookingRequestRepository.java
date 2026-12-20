package com.campusnest.repository;

import com.campusnest.entity.BookingRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BookingRequestRepository extends JpaRepository<BookingRequest, UUID> {
}
