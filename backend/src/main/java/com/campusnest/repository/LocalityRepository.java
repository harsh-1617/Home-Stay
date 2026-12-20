package com.campusnest.repository;

import com.campusnest.entity.Locality;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LocalityRepository extends JpaRepository<Locality, UUID> {

    Optional<Locality> findByName(String name);

    List<Locality> findAllByOrderByNameAsc();
}
