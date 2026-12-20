package com.campusnest.repository;

import com.campusnest.entity.College;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CollegeRepository extends JpaRepository<College, UUID> {

    Optional<College> findByName(String name);
}
