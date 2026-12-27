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
import com.homestay.entity.Photo;
import com.homestay.entity.Property;
import com.homestay.entity.PropertyStatus;
import com.homestay.entity.Review;
import com.homestay.entity.ReviewStatus;
import com.homestay.entity.Room;
import com.homestay.repository.PhotoRepository;
import com.homestay.repository.PropertyRepository;
import com.homestay.repository.ReviewRepository;
import com.homestay.repository.RoomRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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

    private static final int MAX_REVIEW_PAGE_SIZE = 50;

    private final PropertyRepository propertyRepository;
    private final RoomRepository roomRepository;
    private final PhotoRepository photoRepository;
    private final ReviewRepository reviewRepository;

    public ListingService(PropertyRepository propertyRepository,
                          RoomRepository roomRepository,
                          PhotoRepository photoRepository,
                          ReviewRepository reviewRepository) {
        this.propertyRepository = propertyRepository;
        this.roomRepository = roomRepository;
        this.photoRepository = photoRepository;
        this.reviewRepository = reviewRepository;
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

        return PageResponse.of(toCards(page.getContent()), page);
    }

    /**
     * Maps properties to cards in one batch (rooms and photos fetched once).
     * Reused by search results and saved homes.
     */
    @Transactional(readOnly = true)
    public List<ListingCardResponse> toCards(List<Property> properties) {
        if (properties.isEmpty()) {
            return List.of();
        }

        List<UUID> ids = properties.stream().map(Property::getId).toList();
        Map<UUID, List<Room>> roomsByProperty = roomRepository.findByProperty_IdIn(ids).stream()
                .collect(Collectors.groupingBy(room -> room.getProperty().getId()));
        Map<UUID, List<Photo>> photosByProperty = photoRepository
                .findByProperty_IdInOrderBySortOrderAsc(ids).stream()
                .collect(Collectors.groupingBy(photo -> photo.getProperty().getId()));

        return properties.stream()
                .map(property -> toCard(
                        property,
                        roomsByProperty.getOrDefault(property.getId(), List.of()),
                        photosByProperty.getOrDefault(property.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ListingDetailResponse getListing(UUID id) {
        Property property = propertyRepository.findByIdAndStatus(id, PropertyStatus.PUBLISHED)
                .orElseThrow(() -> new EntityNotFoundException("Listing not found"));

        List<ListingPhotoDto> photos = photoRepository.findByProperty_IdOrderBySortOrderAsc(id).stream()
                .sorted(Comparator.comparing((Photo photo) -> photo.isCover()).reversed()
                        .thenComparing(Photo::getSortOrder))
                .map(this::toPhotoDto)
                .toList();

        List<ListingRoomDto> rooms = roomRepository
                .findByProperty_IdOrderByMonthlyRentAscNameAsc(id).stream()
                .map(this::toRoomDto)
                .toList();

        List<AmenityDto> amenities = property.getAmenities().stream()
                .sorted(Comparator.comparing(Amenity::getLabel))
                .map(amenity -> new AmenityDto(amenity.getId(), amenity.getCode(), amenity.getLabel()))
                .toList();

        return new ListingDetailResponse(
                property.getId(),
                property.getTitle(),
                property.getDescription(),
                property.getAddressLine(),
                property.getLocality().getName(),
                property.getPropertyType(),
                property.getGenderPolicy(),
                property.getRules(),
                property.getAvgRating() != null ? property.getAvgRating() : BigDecimal.ZERO,
                property.getReviewCount(),
                photos,
                rooms,
                amenities,
                property.getOwner().getFullName());
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewDto> listReviews(UUID propertyId, int page, int size) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be 0 or more");
        }
        if (size < 1 || size > MAX_REVIEW_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "size must be between 1 and " + MAX_REVIEW_PAGE_SIZE);
        }
        if (!propertyRepository.existsByIdAndStatus(propertyId, PropertyStatus.PUBLISHED)) {
            throw new EntityNotFoundException("Listing not found");
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Review> reviews = reviewRepository
                .findByProperty_IdAndStatus(propertyId, ReviewStatus.VISIBLE, pageable);
        List<ReviewDto> content = reviews.getContent().stream()
                .map(this::toReviewDto)
                .toList();
        return PageResponse.of(content, reviews);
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

    private ListingPhotoDto toPhotoDto(Photo photo) {
        return new ListingPhotoDto(
                photo.getId(),
                photo.getStoragePath(),
                photo.getThumbPath(),
                photo.getCaption(),
                photo.isCover());
    }

    private ListingRoomDto toRoomDto(Room room) {
        return new ListingRoomDto(
                room.getId(),
                room.getName(),
                room.getRoomType(),
                room.getBedsTotal(),
                room.getBedsAvailable(),
                room.getMonthlyRent(),
                room.getDeposit(),
                room.isFurnished(),
                room.isAttachedBath(),
                room.isAc(),
                room.getAvailableFrom(),
                room.getMinStayMonths());
    }

    private ReviewDto toReviewDto(Review review) {
        return new ReviewDto(
                review.getId(),
                review.getStudent().getFullName(),
                review.getRatingOverall(),
                review.getRatingCleanliness(),
                review.getRatingSafety(),
                review.getRatingValue(),
                review.getTitle(),
                review.getBody(),
                review.getOwnerReply(),
                review.getRepliedAt(),
                review.getCreatedAt());
    }
}
