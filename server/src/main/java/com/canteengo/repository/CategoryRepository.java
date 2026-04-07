package com.canteengo.repository;

import com.canteengo.model.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CategoryRepository extends JpaRepository<Category, UUID> {

    List<Category> findAllByCanteenIdAndIsActiveTrue(UUID canteenId);

    List<Category> findAllByFoodcourtIdAndIsActiveTrue(UUID foodcourtId);

    Optional<Category> findByIdAndCanteenIdAndIsActiveTrue(UUID id, UUID canteenId);

    Optional<Category> findByIdAndFoodcourtIdAndIsActiveTrue(UUID id, UUID foodcourtId);

    boolean existsByNameAndCanteenId(String name, UUID canteenId);

    boolean existsByNameAndCanteenIdAndIsActiveTrue(String name, UUID canteenId);

    boolean existsByNameAndFoodcourtId(String name, UUID foodcourtId);

    boolean existsByNameAndFoodcourtIdAndIsActiveTrue(String name, UUID foodcourtId);
}
