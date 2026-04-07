package com.canteengo.repository;

import com.canteengo.model.entity.Foodcourt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FoodcourtRepository extends JpaRepository<Foodcourt, UUID> {

    List<Foodcourt> findAllByCanteenIdAndIsActiveTrue(UUID canteenId);

    List<Foodcourt> findAllByCanteenIdOrderByCreatedAtDesc(UUID canteenId);

    Optional<Foodcourt> findByIdAndIsActiveTrue(UUID id);

    Optional<Foodcourt> findByIdAndCanteenIdAndIsActiveTrue(UUID id, UUID canteenId);

    boolean existsByIdAndCanteenIdAndIsActiveTrue(UUID id, UUID canteenId);

    boolean existsByNameAndCanteenId(String name, UUID canteenId);

    boolean existsByNameAndCanteenIdAndIsActiveTrue(String name, UUID canteenId);
}
