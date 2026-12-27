package com.homestay.service;

import com.homestay.dto.ListingCardResponse;
import com.homestay.entity.Favorite;
import com.homestay.entity.Property;
import com.homestay.entity.PropertyStatus;
import com.homestay.repository.FavoriteRepository;
import com.homestay.repository.PropertyRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final PropertyRepository propertyRepository;
    private final ListingService listingService;

    public FavoriteService(FavoriteRepository favoriteRepository,
                           PropertyRepository propertyRepository,
                           ListingService listingService) {
        this.favoriteRepository = favoriteRepository;
        this.propertyRepository = propertyRepository;
        this.listingService = listingService;
    }

    @Transactional
    public void save(UUID userId, UUID propertyId) {
        if (!propertyRepository.existsByIdAndStatus(propertyId, PropertyStatus.PUBLISHED)) {
            throw new EntityNotFoundException("Listing not found");
        }
        favoriteRepository.insertIfAbsent(userId, propertyId);
    }

    @Transactional
    public void remove(UUID userId, UUID propertyId) {
        favoriteRepository.deleteByStudentAndProperty(userId, propertyId);
    }

    @Transactional(readOnly = true)
    public List<ListingCardResponse> listMine(UUID userId) {
        List<Favorite> favorites = favoriteRepository.findByIdStudentIdOrderByCreatedAtDesc(userId);
        if (favorites.isEmpty()) {
            return List.of();
        }

        List<UUID> propertyIds = favorites.stream()
                .map(favorite -> favorite.getId().getPropertyId())
                .toList();
        Map<UUID, Property> publishedById = propertyRepository.findAllById(propertyIds).stream()
                .filter(property -> property.getStatus() == PropertyStatus.PUBLISHED)
                .collect(Collectors.toMap(Property::getId, Function.identity()));

        List<Property> ordered = propertyIds.stream()
                .map(publishedById::get)
                .filter(Objects::nonNull)
                .toList();
        return listingService.toCards(ordered);
    }
}
