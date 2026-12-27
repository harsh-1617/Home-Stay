package com.homestay.controller;

import com.homestay.dto.AmenityDto;
import com.homestay.dto.CollegeDto;
import com.homestay.dto.ListingCardResponse;
import com.homestay.dto.ListingDetailResponse;
import com.homestay.dto.ListingPhotoDto;
import com.homestay.dto.ListingQuery;
import com.homestay.dto.ListingRoomDto;
import com.homestay.dto.LocalityDto;
import com.homestay.dto.PageResponse;
import com.homestay.dto.ReviewDto;
import com.homestay.entity.GenderPolicy;
import com.homestay.entity.PropertyType;
import com.homestay.entity.RoomType;
import com.homestay.exception.GlobalExceptionHandler;
import com.homestay.service.ListingService;
import com.homestay.service.ReferenceDataService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {ListingController.class, ReferenceDataController.class})
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class ListingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ListingService listingService;

    @MockitoBean
    private ReferenceDataService referenceDataService;

    @Test
    void listsLocalitiesCollegesAndAmenitiesAsDtos() throws Exception {
        UUID id = UUID.randomUUID();
        when(referenceDataService.listLocalities())
                .thenReturn(List.of(new LocalityDto(id, "Akota", 22.29, 73.16)));
        when(referenceDataService.listColleges())
                .thenReturn(List.of(new CollegeDto(id, "Navrachana University", 22.29, 73.12)));
        when(referenceDataService.listAmenities())
                .thenReturn(List.of(new AmenityDto(id, "wifi", "WiFi")));

        mockMvc.perform(get("/api/localities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].name").value("Akota"));
        mockMvc.perform(get("/api/colleges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Navrachana University"));
        mockMvc.perform(get("/api/amenities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("wifi"))
                .andExpect(jsonPath("$[0].label").value("WiFi"));
    }

    @Test
    void bindsListingQueryFiltersAndReturnsPageShape() throws Exception {
        UUID localityId = UUID.randomUUID();
        ListingCardResponse card = new ListingCardResponse(
                UUID.randomUUID(),
                "Cozy PG for girls in Akota",
                "Akota",
                PropertyType.PG,
                GenderPolicy.FEMALE_ONLY,
                new BigDecimal("6500.00"),
                new BigDecimal("4.5"),
                3,
                2,
                "https://example.test/cover.jpg");
        when(listingService.search(any(ListingQuery.class)))
                .thenReturn(new PageResponse<>(List.of(card), 1, 6, 7, 2));

        mockMvc.perform(get("/api/listings")
                        .param("locality", localityId.toString())
                        .param("minRent", "5000")
                        .param("maxRent", "8000")
                        .param("roomType", "PRIVATE")
                        .param("gender", "FEMALE_ONLY")
                        .param("sort", "cheapest")
                        .param("page", "1")
                        .param("size", "6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Cozy PG for girls in Akota"))
                .andExpect(jsonPath("$.content[0].bedsLeft").value(2))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(6))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(2));

        ArgumentCaptor<ListingQuery> captor = ArgumentCaptor.forClass(ListingQuery.class);
        verify(listingService).search(captor.capture());
        ListingQuery query = captor.getValue();
        assertEquals(localityId, query.locality());
        assertEquals(new BigDecimal("5000"), query.minRent());
        assertEquals(new BigDecimal("8000"), query.maxRent());
        assertEquals(RoomType.PRIVATE, query.roomType());
        assertEquals(GenderPolicy.FEMALE_ONLY, query.gender());
        assertEquals("cheapest", query.sort());
        assertEquals(1, query.page());
        assertEquals(6, query.size());
    }

    @Test
    void appliesDefaultListingQueryValues() throws Exception {
        when(listingService.search(any(ListingQuery.class)))
                .thenReturn(new PageResponse<>(List.of(), 0, 12, 0, 0));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk());

        ArgumentCaptor<ListingQuery> captor = ArgumentCaptor.forClass(ListingQuery.class);
        verify(listingService).search(captor.capture());
        assertEquals("newest", captor.getValue().sort());
        assertEquals(0, captor.getValue().page());
        assertEquals(12, captor.getValue().size());
    }

    @Test
    void rejectsInvalidSortAndEnumValuesWithValidationErrorShape() throws Exception {
        mockMvc.perform(get("/api/listings").param("sort", "price"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.sort").exists());

        mockMvc.perform(get("/api/listings").param("roomType", "TRIPLE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.roomType").exists());
    }

    @Test
    void returnsListingDetailWithoutOwnerContactDetails() throws Exception {
        UUID listingId = UUID.randomUUID();
        ListingDetailResponse detail = new ListingDetailResponse(
                listingId,
                "Cozy PG for girls in Akota",
                "A quiet home near the college.",
                "12, Akota Road, Vadodara",
                "Akota",
                PropertyType.PG,
                GenderPolicy.FEMALE_ONLY,
                "No smoking",
                new BigDecimal("4.5"),
                3,
                List.of(new ListingPhotoDto(UUID.randomUUID(), "https://example.test/full.jpg",
                        "https://example.test/thumb.jpg", "Front view", true)),
                List.of(new ListingRoomDto(UUID.randomUUID(), "Room A", RoomType.PRIVATE,
                        2, 1, new BigDecimal("6500.00"), new BigDecimal("13000.00"),
                        true, true, false, LocalDate.of(2026, 1, 15), 6)),
                List.of(new AmenityDto(UUID.randomUUID(), "wifi", "WiFi")),
                "Priya Owner");

        when(listingService.getListing(listingId)).thenReturn(detail);

        mockMvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId.toString()))
                .andExpect(jsonPath("$.title").value("Cozy PG for girls in Akota"))
                .andExpect(jsonPath("$.localityName").value("Akota"))
                .andExpect(jsonPath("$.ownerDisplayName").value("Priya Owner"))
                .andExpect(jsonPath("$.ownerEmail").doesNotExist())
                .andExpect(jsonPath("$.ownerPhone").doesNotExist())
                .andExpect(jsonPath("$.photos[0].cover").value(true))
                .andExpect(jsonPath("$.rooms[0].name").value("Room A"))
                .andExpect(jsonPath("$.rooms[0].monthlyRent").value(6500.00))
                .andExpect(jsonPath("$.amenities[0].code").value("wifi"))
                .andExpect(jsonPath("$.amenities[0].label").value("WiFi"));
    }

    @Test
    void returnsNotFoundWhenListingIsMissingOrUnpublished() throws Exception {
        UUID listingId = UUID.randomUUID();
        when(listingService.getListing(listingId))
                .thenThrow(new EntityNotFoundException("Listing not found"));

        mockMvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Listing not found"));
    }

    @Test
    void returnsPagedVisibleReviewsNewestFirstFromService() throws Exception {
        UUID listingId = UUID.randomUUID();
        ReviewDto review = new ReviewDto(
                UUID.randomUUID(),
                "Aarav Shah",
                4,
                5,
                4,
                4,
                "Great stay",
                "Clean room and helpful owner.",
                "Thanks for staying with us!",
                Instant.parse("2026-01-05T10:00:00Z"),
                Instant.parse("2026-01-04T10:00:00Z"));
        when(listingService.listReviews(listingId, 0, 2))
                .thenReturn(new PageResponse<>(List.of(review), 0, 2, 3, 2));

        mockMvc.perform(get("/api/listings/{id}/reviews", listingId)
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].studentName").value("Aarav Shah"))
                .andExpect(jsonPath("$.content[0].ratingOverall").value(4))
                .andExpect(jsonPath("$.content[0].title").value("Great stay"))
                .andExpect(jsonPath("$.content[0].ownerReply").value("Thanks for staying with us!"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        verify(listingService).listReviews(listingId, 0, 2);
    }
}
