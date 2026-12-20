package com.campusnest.service;

import com.campusnest.dto.ListingCardResponse;
import com.campusnest.dto.ListingQuery;
import com.campusnest.dto.PageResponse;
import com.campusnest.entity.Photo;
import com.campusnest.entity.Property;
import com.campusnest.entity.Room;
import com.campusnest.repository.PhotoRepository;
import com.campusnest.repository.PropertyRepository;
import com.campusnest.repository.RoomRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ListingService {

    private final PropertyRepository propertyRepository;
    private final RoomRepository roomRepository;
    private final PhotoRepository photoRepository;

    public ListingService(PropertyRepository propertyRepository,
                          RoomRepository roomRepository,
                          PhotoRepository photoRepository) {
        this.propertyRepository = propertyRepository;
        this.roomRepository = roomRepository;
        this.photoRepository = photoRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ListingCardResponse> search(ListingQuery query) {
        if (query.minRent() != null && query.maxRent() != null
                && query.minRent().compareTo(query.maxRent()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "minRent must be less than or equal to maxRent");
        }

        Pageable pageable = PageRequest.of(query.page(), query.size());
        Page<Property> page = propertyRepository.findAll(ListingSpecifications.matching(query), pageable);

        List<UUID> ids = page.getContent().stream().map(Property::getId).toList();
        if (ids.isEmpty()) {
            return PageResponse.of(List.of(), page);
        }

        Map<UUID, List<Room>> roomsByProperty = roomRepository.findByProperty_IdIn(ids).stream()
                .collect(Collectors.groupingBy(room -> room.getProperty().getId()));
        Map<UUID, List<Photo>> photosByProperty = photoRepository
                .findByProperty_IdInOrderBySortOrderAsc(ids).stream()
                .collect(Collectors.groupingBy(photo -> photo.getProperty().getId()));

        List<ListingCardResponse> cards = page.getContent().stream()
                .map(property -> toCard(
                        property,
                        roomsByProperty.getOrDefault(property.getId(), List.of()),
                        photosByProperty.getOrDefault(property.getId(), List.of())))
                .toList();

        return PageResponse.of(cards, page);
    }

    private ListingCardResponse toCard(Property property, List<Room> rooms, List<Photo> photos) {
        BigDecimal rentFrom = rooms.stream()
                .map(Room::getMonthlyRent)
                .min(Comparator.naturalOrder())
                .orElse(null);
        int bedsLeft = rooms.stream().mapToInt(Room::getBedsAvailable).sum();
        Photo cover = photos.stream()
                .filter(Photo::isCover)
                .findFirst()
                .orElse(photos.isEmpty() ? null : photos.get(0));
        String coverUrl = cover == null
                ? null
                : (cover.getThumbPath() != null ? cover.getThumbPath() : cover.getStoragePath());

        return new ListingCardResponse(
                property.getId(),
                property.getTitle(),
                property.getLocality().getName(),
                property.getPropertyType(),
                property.getGenderPolicy(),
                rentFrom,
                property.getAvgRating() != null ? property.getAvgRating() : BigDecimal.ZERO,
                property.getReviewCount(),
                bedsLeft,
                coverUrl);
    }
}
