package com.campusnest.service;

import com.campusnest.dto.ListingQuery;
import com.campusnest.entity.Property;
import com.campusnest.entity.PropertyStatus;
import com.campusnest.entity.Room;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Builds the WHERE/ORDER BY for listing search. Room-level filters use EXISTS,
 * so a property matches only when one of its rooms satisfies all room filters.
 */
public final class ListingSpecifications {

    private ListingSpecifications() {
    }

    public static Specification<Property> matching(ListingQuery query) {
        return (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), PropertyStatus.PUBLISHED));

            if (query.locality() != null) {
                predicates.add(cb.equal(root.get("locality").get("id"), query.locality()));
            }
            if (query.gender() != null) {
                predicates.add(cb.equal(root.get("genderPolicy"), query.gender()));
            }

            // Also guarantees the property has at least one room.
            Subquery<UUID> roomExists = criteriaQuery.subquery(UUID.class);
            Root<Room> room = roomExists.from(Room.class);
            List<Predicate> roomPredicates = new ArrayList<>();
            roomPredicates.add(cb.equal(room.get("property"), root));
            if (query.roomType() != null) {
                roomPredicates.add(cb.equal(room.get("roomType"), query.roomType()));
            }
            if (query.minRent() != null) {
                roomPredicates.add(cb.greaterThanOrEqualTo(room.get("monthlyRent"), query.minRent()));
            }
            if (query.maxRent() != null) {
                roomPredicates.add(cb.lessThanOrEqualTo(room.get("monthlyRent"), query.maxRent()));
            }
            roomExists.select(room.get("id")).where(roomPredicates.toArray(Predicate[]::new));
            predicates.add(cb.exists(roomExists));

            applySort(criteriaQuery, cb, root, query.sort());
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static void applySort(CriteriaQuery<?> query, CriteriaBuilder cb, Root<Property> root, String sort) {
        // The count query built by Spring Data must not carry ORDER BY.
        Class<?> resultType = query.getResultType();
        if (resultType == Long.class || resultType == long.class) {
            return;
        }

        switch (sort) {
            case "cheapest" -> {
                Subquery<BigDecimal> minRent = query.subquery(BigDecimal.class);
                Root<Room> room = minRent.from(Room.class);
                minRent.select(cb.min(room.get("monthlyRent")))
                        .where(cb.equal(room.get("property"), root));
                query.orderBy(
                        cb.asc(minRent),
                        cb.desc(root.get("avgRating")),
                        cb.asc(root.get("title")));
            }
            case "best_rated" -> query.orderBy(
                    cb.desc(root.get("avgRating")),
                    cb.desc(root.get("reviewCount")),
                    cb.desc(root.get("createdAt")),
                    cb.asc(root.get("title")));
            default -> query.orderBy(
                    cb.desc(root.get("createdAt")),
                    cb.asc(root.get("title")));
        }
    }
}
