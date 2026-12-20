package com.campusnest.controller;

import com.campusnest.dto.AmenityDto;
import com.campusnest.dto.CollegeDto;
import com.campusnest.dto.ListingCardResponse;
import com.campusnest.dto.ListingQuery;
import com.campusnest.dto.LocalityDto;
import com.campusnest.dto.PageResponse;
import com.campusnest.entity.GenderPolicy;
import com.campusnest.entity.PropertyType;
import com.campusnest.entity.RoomType;
import com.campusnest.exception.GlobalExceptionHandler;
import com.campusnest.service.ListingService;
import com.campusnest.service.ReferenceDataService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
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
}
