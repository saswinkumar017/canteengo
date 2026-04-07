package com.canteengo.repository;

import com.canteengo.model.entity.OrderSequence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderSequenceRepository extends JpaRepository<OrderSequence, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT os FROM OrderSequence os WHERE os.foodcourtId = :foodcourtId AND os.date = :date")
    Optional<OrderSequence> findByFoodcourtIdAndDateForUpdate(
            @Param("foodcourtId") UUID foodcourtId,
            @Param("date") LocalDate date);

    Optional<OrderSequence> findByFoodcourtIdAndDate(UUID foodcourtId, LocalDate date);
}
