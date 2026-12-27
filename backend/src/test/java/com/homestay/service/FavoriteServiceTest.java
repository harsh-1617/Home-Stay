package com.homestay.service;

import com.homestay.dto.ListingCardResponse;
import com.homestay.entity.Favorite;
import com.homestay.entity.FavoriteId;
import com.homestay.entity.GenderPolicy;
import com.homestay.entity.Locality;
import com.homestay.entity.Property;
import com.homestay.entity.PropertyStatus;
import com.homestay.entity.PropertyType;
import com.homestay.repository.FavoriteRepository;
import com.homestay.repository.PropertyRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock
    private FavoriteRepository favoriteRepository;

    @Mock
    private PropertyRepository propertyRepository;

    @Mock
    private ListingService listingService;

    @InjectMocks
    private FavoriteService favoriteService;

    @Test
    void saveInsertsPublishedPropertyAndIgnoresDuplicates() {
        UUID studentId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        when(propertyRepository.existsByIdAndStatus(propertyId, PropertyStatus.PUBLISHED)).thenReturn(true);
        when(favoriteRepository.insertIfAbsent(studentId, propertyId)).thenReturn(1, 0);

        favoriteService.save(studentId, propertyId);
        assertDoesNotThrow(() -> favoriteService.save(studentId, propertyId));

        verify(favoriteRepository, org.mockito.Mockito.times(2)).insertIfAbsent(studentId, propertyId);
    }

    @Test
    void saveRejectsUnknownOrUnpublishedPropertyWith404() {
        UUID studentId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        when(propertyRepository.existsByIdAndStatus(propertyId, PropertyStatus.PUBLISHED)).thenReturn(false);

        EntityNotFoundException error = assertThrows(
                EntityNotFoundException.class, () -> favoriteService.save(studentId, propertyId));

        assertEquals("Listing not found", error.getMessage());
        verify(favoriteRepository, never()).insertIfAbsent(studentId, propertyId);
    }

    @Test
    void removeDeletesAndIsIdempotentWhenNothingMatches() {
        UUID studentId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        when(favoriteRepository.deleteByStudentAndProperty(studentId, propertyId)).thenReturn(1, 0);

        favoriteService.remove(studentId, propertyId);
        assertDoesNotThrow(() -> favoriteService.remove(studentId, propertyId));

        verify(favoriteRepository, org.mockito.Mockito.times(2))
                .deleteByStudentAndProperty(studentId, propertyId);
    }

    @Test
    void listMineMapsOnlyPublishedPropertiesInSavedOrder() {
        UUID studentId = UUID.randomUUID();
        Property firstPublished = property("First saved");
        Property unpublished = property("Unpublished");
        unpublished.setStatus(PropertyStatus.DRAFT);
        Property secondPublished = property("Second saved");
        Property deleted = property("Deleted");

        List<Favorite> favorites = List.of(
                favorite(studentId, firstPublished.getId()),
                favorite(studentId, unpublished.getId()),
                favorite(studentId, secondPublished.getId()),
                favorite(studentId, deleted.getId()));
        when(favoriteRepository.findByIdStudentIdOrderByCreatedAtDesc(studentId)).thenReturn(favorites);
        when(propertyRepository.findAllById(List.of(
                firstPublished.getId(), unpublished.getId(), secondPublished.getId(), deleted.getId())))
                .thenReturn(List.of(secondPublished, unpublished, firstPublished));

        ListingCardResponse firstCard = card(firstPublished.getId(), "First saved");
        ListingCardResponse secondCard = card(secondPublished.getId(), "Second saved");
        when(listingService.toCards(List.of(firstPublished, secondPublished)))
                .thenReturn(List.of(firstCard, secondCard));

        List<ListingCardResponse> result = favoriteService.listMine(studentId);

        assertEquals(List.of(firstCard, secondCard), result);
        verify(listingService).toCards(List.of(firstPublished, secondPublished));
    }

    @Test
    void listMineReturnsEmptyListWithoutQueryingCards() {
        UUID studentId = UUID.randomUUID();
        when(favoriteRepository.findByIdStudentIdOrderByCreatedAtDesc(studentId)).thenReturn(List.of());

        List<ListingCardResponse> result = favoriteService.listMine(studentId);

        assertTrue(result.isEmpty());
        verifyNoInteractions(propertyRepository);
        verify(listingService, never()).toCards(anyList());
    }

    private Favorite favorite(UUID studentId, UUID propertyId) {
        Favorite favorite = new Favorite();
        favorite.setId(new FavoriteId(studentId, propertyId));
        return favorite;
    }

    private Property property(String title) {
        Locality locality = new Locality();
        locality.setName("Akota");
        locality.setLat(22.29);
        locality.setLng(73.16);

        Property property = new Property();
        property.setId(UUID.randomUUID());
        property.setLocality(locality);
        property.setTitle(title);
        property.setPropertyType(PropertyType.PG);
        property.setGenderPolicy(GenderPolicy.ANY);
        property.setStatus(PropertyStatus.PUBLISHED);
        property.setAvgRating(BigDecimal.ZERO);
        return property;
    }

    private ListingCardResponse card(UUID id, String title) {
        return new ListingCardResponse(
                id, title, "Akota", PropertyType.PG, GenderPolicy.ANY,
                new BigDecimal("6500.00"), BigDecimal.ZERO, 0, 2, "https://example.test/cover.jpg");
    }
}
