package com.homestay.service;

import com.homestay.dto.AmenityDto;
import com.homestay.dto.ListingCardResponse;
import com.homestay.dto.ListingDetailResponse;
import com.homestay.dto.ListingPhotoDto;
import com.homestay.dto.ListingQuery;
import com.homestay.dto.ListingRoomDto;
import com.homestay.dto.PageResponse;
import com.homestay.dto.ReviewDto;
import com.homestay.entity.Amenity;
import com.homestay.entity.BookingRequest;
import com.homestay.entity.GenderPolicy;
import com.homestay.entity.Locality;
import com.homestay.entity.Photo;
import com.homestay.entity.Property;
import com.homestay.entity.PropertyStatus;
import com.homestay.entity.PropertyType;
import com.homestay.entity.RequestStatus;
import com.homestay.entity.RequestType;
import com.homestay.entity.Review;
import com.homestay.entity.ReviewStatus;
import com.homestay.entity.Role;
import com.homestay.entity.Room;
import com.homestay.entity.RoomType;
import com.homestay.entity.User;
import com.homestay.repository.AmenityRepository;
import com.homestay.repository.BookingRequestRepository;
import com.homestay.repository.LocalityRepository;
import com.homestay.repository.PhotoRepository;
import com.homestay.repository.PropertyRepository;
import com.homestay.repository.ReviewRepository;
import com.homestay.repository.RoomRepository;
import com.homestay.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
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

    @Autowired
    private PhotoRepository photoRepository;

    @Autowired
    private AmenityRepository amenityRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private BookingRequestRepository bookingRequestRepository;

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

    @Test
    void returnsPublishedListingDetailWithCoverFirstPhotosRoomsAndAmenities() {
        Property property = saveProperty(
                "Detail test home",
                "4.0",
                2,
                Instant.now(),
                new RoomInput(RoomType.PRIVATE, "5000.00"),
                new RoomInput(RoomType.SHARED, "3000.00"));
        List<Amenity> amenities = amenityRepository.findAllByOrderByLabelAsc().stream()
                .limit(2)
                .toList();
        property.getAmenities().addAll(amenities);
        propertyRepository.saveAndFlush(property);

        savePhoto(property, "photo-sort-0", "First by sort order", 0, false);
        Photo cover = savePhoto(property, "photo-cover", "Cover photo", 2, true);
        savePhoto(property, "photo-sort-1", "Second by sort order", 1, false);

        ListingDetailResponse detail = listingService.getListing(property.getId());

        assertEquals(property.getId(), detail.id());
        assertEquals("Detail test home", detail.title());
        assertEquals("A test property for listing search.", detail.description());
        assertEquals("1, Test Road, Vadodara", detail.addressLine());
        assertEquals("Akota", detail.localityName());
        assertEquals(PropertyType.FLAT, detail.propertyType());
        assertEquals(GenderPolicy.ANY, detail.genderPolicy());
        assertEquals("Test rules", detail.rules());
        assertEquals(new BigDecimal("4.0"), detail.avgRating());
        assertEquals(2, detail.reviewCount());
        assertEquals("Rakesh Patel", detail.ownerDisplayName());

        assertEquals(2, detail.rooms().size());
        ListingRoomDto cheapestRoom = detail.rooms().get(0);
        assertEquals(RoomType.SHARED, cheapestRoom.roomType());
        assertEquals(new BigDecimal("3000.00"), cheapestRoom.monthlyRent());
        assertEquals(new BigDecimal("6000.00"), cheapestRoom.deposit());
        assertEquals(1, cheapestRoom.bedsTotal());
        assertEquals(1, cheapestRoom.bedsAvailable());
        assertTrue(cheapestRoom.furnished());
        assertEquals(6, cheapestRoom.minStayMonths());

        assertEquals(2, detail.amenities().size());
        List<String> amenityLabels = detail.amenities().stream()
                .map(AmenityDto::label)
                .toList();
        assertEquals(amenities.stream().map(Amenity::getLabel).sorted().toList(), amenityLabels);

        assertEquals(3, detail.photos().size());
        ListingPhotoDto firstPhoto = detail.photos().get(0);
        assertTrue(firstPhoto.cover());
        assertEquals(cover.getId(), firstPhoto.id());
        assertEquals("photo-cover", firstPhoto.url());
        assertEquals(List.of("photo-sort-0", "photo-sort-1"),
                detail.photos().stream().skip(1).map(ListingPhotoDto::url).toList());
    }

    @Test
    void rejectsUnknownAndUnpublishedListingsWithNotFound() {
        assertThrows(EntityNotFoundException.class,
                () -> listingService.getListing(UUID.randomUUID()));

        Property draft = saveProperty("Draft detail home", "0.0", 0, Instant.now(),
                new RoomInput(RoomType.PRIVATE, "3500.00"));
        draft.setStatus(PropertyStatus.DRAFT);
        propertyRepository.saveAndFlush(draft);

        assertThrows(EntityNotFoundException.class,
                () -> listingService.getListing(draft.getId()));
        assertThrows(EntityNotFoundException.class,
                () -> listingService.listReviews(draft.getId(), 0, 10));
    }

    @Test
    void returnsPagedVisibleReviewsNewestFirst() {
        Property property = saveProperty("Reviewed test home", "4.0", 3, Instant.now(),
                new RoomInput(RoomType.PRIVATE, "4500.00"));
        Room room = roomRepository.findByProperty_IdOrderByMonthlyRentAscNameAsc(property.getId())
                .get(0);
        Instant now = Instant.now();

        saveReview(property, room, saveStudent("reviewer1@test.com", "Reviewer One"),
                "Oldest", now.minusSeconds(3600), ReviewStatus.VISIBLE);
        saveReview(property, room, saveStudent("reviewer2@test.com", "Reviewer Two"),
                "Hidden newest", now, ReviewStatus.HIDDEN);
        saveReview(property, room, saveStudent("reviewer3@test.com", "Reviewer Three"),
                "Newest visible", now.minusSeconds(600), ReviewStatus.VISIBLE);
        saveReview(property, room, saveStudent("reviewer4@test.com", "Reviewer Four"),
                "Middle visible", now.minusSeconds(1800), ReviewStatus.VISIBLE);

        PageResponse<ReviewDto> firstPage = listingService.listReviews(property.getId(), 0, 2);

        assertEquals(3, firstPage.totalElements());
        assertEquals(0, firstPage.page());
        assertEquals(2, firstPage.size());
        assertEquals(2, firstPage.totalPages());
        assertEquals(2, firstPage.content().size());
        assertEquals(List.of("Newest visible", "Middle visible"),
                firstPage.content().stream().map(ReviewDto::title).toList());
        assertEquals("Reviewer Three", firstPage.content().get(0).studentName());
        assertEquals(4, firstPage.content().get(0).ratingOverall());
        assertEquals(4, firstPage.content().get(0).ratingCleanliness());
        assertEquals(4, firstPage.content().get(0).ratingSafety());
        assertEquals(4, firstPage.content().get(0).ratingValue());
        assertNotNull(firstPage.content().get(0).createdAt());

        PageResponse<ReviewDto> secondPage = listingService.listReviews(property.getId(), 1, 2);
        assertEquals(1, secondPage.content().size());
        assertEquals("Oldest", secondPage.content().get(0).title());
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

    private Photo savePhoto(Property property,
                            String path,
                            String caption,
                            int sortOrder,
                            boolean cover) {
        Photo photo = new Photo();
        photo.setProperty(property);
        photo.setStoragePath(path);
        photo.setThumbPath(path + "-thumb");
        photo.setCaption(caption);
        photo.setSortOrder(sortOrder);
        photo.setCover(cover);
        return photoRepository.saveAndFlush(photo);
    }

    private User saveStudent(String email, String fullName) {
        User student = new User();
        student.setEmail(email);
        student.setPasswordHash("test-password-hash");
        student.setRole(Role.STUDENT);
        student.setFullName(fullName);
        student.setPhone("9999999999");
        return userRepository.saveAndFlush(student);
    }

    private Review saveReview(Property property,
                              Room room,
                              User student,
                              String title,
                              Instant createdAt,
                              ReviewStatus status) {
        BookingRequest request = new BookingRequest();
        request.setStudent(student);
        request.setRoom(room);
        request.setType(RequestType.VISIT);
        request.setStatus(RequestStatus.ACCEPTED);
        request.setMoveInDate(LocalDate.now());
        request.setDurationMonths(6);
        BookingRequest savedRequest = bookingRequestRepository.saveAndFlush(request);

        Review review = new Review();
        review.setProperty(property);
        review.setStudent(student);
        review.setBookingRequest(savedRequest);
        review.setRatingOverall(4);
        review.setRatingCleanliness(4);
        review.setRatingSafety(4);
        review.setRatingValue(4);
        review.setTitle(title);
        review.setBody("Body for " + title);
        review.setStatus(status);
        review.setCreatedAt(createdAt);
        return reviewRepository.saveAndFlush(review);
    }
}
