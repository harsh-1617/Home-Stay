package com.campusnest.seed;

import com.campusnest.repository.AmenityRepository;
import com.campusnest.repository.CollegeRepository;
import com.campusnest.repository.LocalityRepository;
import com.campusnest.repository.PhotoRepository;
import com.campusnest.repository.PropertyRepository;
import com.campusnest.repository.RoomRepository;
import com.campusnest.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles({"dev", "seed"})
@Testcontainers
class SchemaAndSeedTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockDataSeeder seeder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LocalityRepository localityRepository;

    @Autowired
    private CollegeRepository collegeRepository;

    @Autowired
    private AmenityRepository amenityRepository;

    @Autowired
    private PropertyRepository propertyRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private PhotoRepository photoRepository;

    @Test
    void flywaySchemaAndSeedAreIdempotent() {
        // The context startup already seeded once; run twice more to prove idempotency.
        seeder.run();
        seeder.run();

        assertEquals(6, userRepository.count());
        assertEquals(8, localityRepository.count());
        assertEquals(5, collegeRepository.count());
        assertEquals(10, amenityRepository.count());
        assertEquals(20, propertyRepository.count());
        assertTrue(roomRepository.count() >= 20, "each property has at least one room");
        assertTrue(photoRepository.count() >= 80, "each property has at least four photos");
    }
}
