package com.campusnest.repository;

import com.campusnest.entity.Favorite;
import com.campusnest.entity.FavoriteId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FavoriteRepository extends JpaRepository<Favorite, FavoriteId> {
}
