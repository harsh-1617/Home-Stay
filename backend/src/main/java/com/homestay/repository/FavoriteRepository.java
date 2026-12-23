package com.homestay.repository;

import com.homestay.entity.Favorite;
import com.homestay.entity.FavoriteId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FavoriteRepository extends JpaRepository<Favorite, FavoriteId> {
}
