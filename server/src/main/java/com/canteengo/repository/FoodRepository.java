package com.canteengo.repository;

import com.canteengo.model.entity.Food;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FoodRepository extends JpaRepository<Food, UUID> {

    List<Food> findAllByCategoryIdAndIsAvailableTrue(UUID categoryId);

    List<Food> findAllByCategoryIdOrderByCreatedAtDesc(UUID categoryId, Pageable pageable);

    List<Food> findAllByCanteenIdAndIsAvailableTrue(UUID canteenId);

    List<Food> findAllByFoodcourtIdAndIsAvailableTrue(UUID foodcourtId);

    Optional<Food> findByIdAndIsAvailableTrue(UUID id);

    Optional<Food> findByIdAndCanteenId(UUID id, UUID canteenId);

    Optional<Food> findByIdAndFoodcourtId(UUID id, UUID foodcourtId);

    boolean existsByNameAndCategoryId(String name, UUID categoryId);

    boolean existsByNameAndCategoryIdAndIsAvailableTrue(String name, UUID categoryId);

    @Modifying
    @Transactional
    @Query("UPDATE Food f SET f.stockCount = f.stockCount - :quantity WHERE f.id = :foodId AND f.stockCount >= :quantity")
    int decrementStock(@Param("foodId") UUID foodId, @Param("quantity") int quantity);

    @Modifying
    @Transactional
    @Query("UPDATE Food f SET f.isAvailable = false WHERE f.id = :foodId AND f.stockCount = 0")
    void markUnavailableIfOutOfStock(@Param("foodId") UUID foodId);

    @Modifying
    @Transactional
    @Query("UPDATE Food f SET f.stockCount = f.stockCount + :quantity WHERE f.id = :foodId AND f.stockCount IS NOT NULL")
    int incrementStock(@Param("foodId") UUID foodId, @Param("quantity") int quantity);

    @Modifying
    @Transactional(propagation = Propagation.MANDATORY)
    @Query("UPDATE Food f SET " +
           "f.stockCount = f.stockCount - :quantity, " +
           "f.isAvailable = CASE " +
           "WHEN (f.stockCount - :quantity) <= 0 THEN false " +
           "ELSE f.isAvailable END " +
           "WHERE f.id = :foodId " +
           "AND f.stockCount >= :quantity")
    int decrementStockAtomic(
            @Param("foodId") UUID foodId,
            @Param("quantity") int quantity);
}
