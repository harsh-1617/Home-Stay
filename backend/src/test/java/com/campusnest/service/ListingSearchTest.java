package com.campusnest.service;

import com.campusnest.dto.ListingCardResponse;
import com.campusnest.dto.ListingQuery;
import com.campusnest.dto.PageResponse;
import com.campusnest.entity.GenderPolicy;
import com.campusnest.entity.Locality;
import com.campusnest.entity.Property;
import com.campusnest.entity.PropertyStatus;
import com.campusnest.entity.PropertyType;
import com.campusnest.entity.Room;
import com.campusnest.entity.RoomType;
import com.campusnest.entity.User;
import com.campusnest.repository.LocalityRepository;
import com.campusnest.repository.PropertyRepository;
import com.campusnest.repository.RoomRepository;
import com.campusnest.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles({"dev", "seed"})
@Testcontainers
@Transactional
class ListingSearchTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private ListingService listingService;

    @Autowired
    private PropertyRepository propertyRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private LocalityRepository localityRepository;

    @Autowired
    private UserRepository userRepository;

    private record RoomInput(RoomType roomType, String monthlyRent) {
    }

    @Test
    void returnsPublishedCardsWithPaginationAndDtoFields() {
        PageResponse<ListingCardResponse> result = search(null, null, null, null, null, null, null, null);

        assertEquals(20, result.totalElements());
        assertEquals(0, result.page());
        assertEquals(12, result.size());
        assertEquals(2, result.totalPages());
        assertEquals(12, result.content().size());
        assertTrue(result.content().stream().allMatch(card ->
                card.id() != null
                        && card.title() != null
                        && card.localityName() != null
                        && card.propertyType() != null
                        && card.genderPolicy() != null
                        && card.rentFrom() != null
                        && card.avgRating() != null
                        && card.coverPhotoUrl() != null));
    }

    @Test
    void filtersByLocalityAndGender() {
        UUID akotaId = localityRepository.findByName("Akota").orElseThrow().getId();

        PageResponse<ListingCardResponse> akota = search(akotaId, null, null, null, null, "newest", 0, 12);
        assertEquals(2, akota.totalElements());
        assertTrue(akota.content().stream().allMatch(card -> "Akota".equals(card.localityName())));

        PageResponse<ListingCardResponse> girlsPg = search(
                akotaId, null, null, null, GenderPolicy.FEMALE_ONLY, "newest", 0, 12);
        assertEquals(1, girlsPg.totalElements());
        ListingCardResponse card = girlsPg.content().get(0);
        assertEquals("Cozy PG for girls in Akota", card.title());
        assertEquals(GenderPolicy.FEMALE_ONLY, card.genderPolicy());
        assertEquals(PropertyType.PG, card.propertyType());
    }

    @Test
    void roomFiltersMustMatchTheSameRoomAndDoNotDuplicateProperties() {
        Property property = saveProperty(
                "Same-room filter test",
                "0.0",
                0,
                Instant.now(),
                new RoomInput(RoomType.PRIVATE, "4001.00"),
                new RoomInput(RoomType.SHARED, "4002.00"));

        PageResponse<ListingCardResponse> privateRoom = search(
                null, "4000", "4001", RoomType.PRIVATE, null, "newest", 0, 12);
        assertEquals(1, privateRoom.totalElements());
        assertEquals(property.getId(), privateRoom.content().get(0).id());

        // No single room is both SHARED and <= 4001, even though the property has
        // one SHARED room and one room within the rent range.
        PageResponse<ListingCardResponse> sharedTooExpensive = search(
                null, "4000", "4001", RoomType.SHARED, null, "newest", 0, 12);
        assertEquals(0, sharedTooExpensive.totalElements());

        PageResponse<ListingCardResponse> sharedInRange = search(
                null, "4002", "4002", RoomType.SHARED, null, "newest", 0, 12);
        assertEquals(1, sharedInRange.totalElements());
        assertEquals(property.getId(), sharedInRange.content().get(0).id());
    }

    @Test
    void sortCheapestUsesLowestRoomRent() {
        Instant now = Instant.now();
        saveProperty("Cheap A", "0.0", 0, now,
                new RoomInput(RoomType.PRIVATE, "3100.00"),
                new RoomInput(RoomType.SHARED, "3900.00"));
        saveProperty("Cheap B", "0.0", 0, now,
                new RoomInput(RoomType.PRIVATE, "3200.00"));
        saveProperty("Cheap C", "0.0", 0, now,
                new RoomInput(RoomType.PRIVATE, "3300.00"));

        PageResponse<ListingCardResponse> result = search(
                null, "3000", "3999", null, null, "cheapest", 0, 12);

        assertEquals(3, result.totalElements());
        assertEquals(List.of("Cheap A", "Cheap B", "Cheap C"), titles(result));
    }

    @Test
    void sortBestRatedBreaksTiesByReviewCount() {
        Instant now = Instant.now();
        saveProperty("Rated low", "3.0", 10, now,
                new RoomInput(RoomType.PRIVATE, "3500.00"));
        saveProperty("Rated high few reviews", "4.5", 2, now,
                new RoomInput(RoomType.PRIVATE, "3501.00"));
        saveProperty("Rated high many reviews", "4.5", 5, now,
                new RoomInput(RoomType.PRIVATE, "3502.00"));

        PageResponse<ListingCardResponse> result = search(
                null, "3000", "3999", null, null, "best_rated", 0, 12);

        assertEquals(3, result.totalElements());
        assertEquals(
                List.of("Rated high many reviews", "Rated high few reviews", "Rated low"),
                titles(result));
    }

    @Test
    void sortNewestUsesCreatedAtDescending() {
        Instant now = Instant.now();
        saveProperty("Oldest test home", "0.0", 0, now.minusSeconds(3600),
                new RoomInput(RoomType.PRIVATE, "3600.00"));
        saveProperty("Middle test home", "0.0", 0, now.minusSeconds(1800),
                new RoomInput(RoomType.PRIVATE, "3601.00"));
        saveProperty("Newest test home", "0.0", 0, now,
                new RoomInput(RoomType.PRIVATE, "3602.00"));

        PageResponse<ListingCardResponse> result = search(
                null, "3000", "3999", null, null, "newest", 0, 12);

        assertEquals(3, result.totalElements());
        assertEquals(
                List.of("Newest test home", "Middle test home", "Oldest test home"),
                titles(result));
    }

    @Test
    void paginationReturnsDifferentPagesWithoutOverlap() {
        PageResponse<ListingCardResponse> first = search(
                null, null, null, null, null, "cheapest", 0, 7);
        PageResponse<ListingCardResponse> second = search(
                null, null, null, null, null, "cheapest", 1, 7);

        assertEquals(20, first.totalElements());
        assertEquals(3, first.totalPages());
        assertEquals(7, first.content().size());
        assertEquals(7, second.content().size());
        assertEquals(1, second.page());

        Set<UUID> ids = new HashSet<>();
        first.content().forEach(card -> assertTrue(ids.add(card.id())));
        second.content().forEach(card -> assertTrue(ids.add(card.id())));
        assertEquals(14, ids.size());
    }

    @Test
    void rejectsMinRentAboveMaxRent() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> search(null, "9000", "5000", null, null, "newest", 0, 12));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertNotNull(error.getReason());
    }

    private PageResponse<ListingCardResponse> search(
            UUID locality,
            String minRent,
            String maxRent,
            RoomType roomType,
            GenderPolicy gender,
            String sort,
            Integer page,
            Integer size) {
        ListingQuery query = new ListingQuery(
                locality,
                minRent == null ? null : new BigDecimal(minRent),
                maxRent == null ? null : new BigDecimal(maxRent),
                roomType,
                gender,
                sort,
                page,
                size);
        return listingService.search(query);
    }

    private List<String> titles(PageResponse<ListingCardResponse> result) {
        return result.content().stream().map(ListingCardResponse::title).collect(Collectors.toList());
    }

    private Property saveProperty(String title,
                                  String avgRating,
                                  int reviewCount,
                                  Instant createdAt,
                                  RoomInput... rooms) {
        User owner = userRepository.findByEmail("owner@demo.com").orElseThrow();
        Locality locality = localityRepository.findByName("Akota").orElseThrow();

        Property property = new Property();
        property.setOwner(owner);
        property.setLocality(locality);
        property.setTitle(title);
        property.setDescription("A test property for listing search.");
        property.setAddressLine("1, Test Road, Vadodara");
        property.setLat(locality.getLat());
        property.setLng(locality.getLng());
        property.setPropertyType(PropertyType.FLAT);
        property.setGenderPolicy(GenderPolicy.ANY);
        property.setRules("Test rules");
        property.setStatus(PropertyStatus.PUBLISHED);
        property.setAvgRating(new BigDecimal(avgRating));
        property.setReviewCount(reviewCount);
        property.setCreatedAt(createdAt);

        Property saved = propertyRepository.save(property);

        for (int i = 0; i < rooms.length; i++) {
            RoomInput input = rooms[i];
            Room room = new Room();
            room.setProperty(saved);
            room.setName("Test Room " + (i + 1));
            room.setRoomType(input.roomType());
            room.setBedsTotal(1);
            room.setBedsAvailable(1);
            room.setMonthlyRent(new BigDecimal(input.monthlyRent()));
            room.setDeposit(new BigDecimal(input.monthlyRent()).multiply(BigDecimal.valueOf(2)));
            room.setFurnished(true);
            room.setAttachedBath(false);
            room.setAc(false);
            room.setAvailableFrom(LocalDate.now().plusDays(1));
            room.setMinStayMonths(6);
            room.setLastConfirmedAt(Instant.now());
            roomRepository.save(room);
        }
        return saved;
    }
}
