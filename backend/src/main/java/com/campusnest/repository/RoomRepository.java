package com.campusnest.repository;

import com.campusnest.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface RoomRepository extends JpaRepository<Room, UUID> {

    List<Room> findByProperty_IdIn(Collection<UUID> propertyIds);
}
