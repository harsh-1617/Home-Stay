package com.homestay.repository;

import com.homestay.entity.Favorite;
import com.homestay.entity.FavoriteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface FavoriteRepository extends JpaRepository<Favorite, FavoriteId> {

    List<Favorite> findByIdStudentIdOrderByCreatedAtDesc(UUID studentId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "insert into favorites (student_id, property_id, created_at) "
            + "values (:studentId, :propertyId, clock_timestamp()) "
            + "on conflict (student_id, property_id) do nothing", nativeQuery = true)
    int insertIfAbsent(@Param("studentId") UUID studentId, @Param("propertyId") UUID propertyId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Favorite f where f.id.studentId = :studentId and f.id.propertyId = :propertyId")
    int deleteByStudentAndProperty(@Param("studentId") UUID studentId, @Param("propertyId") UUID propertyId);
}
