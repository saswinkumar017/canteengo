package com.canteengo.repository;

import com.canteengo.model.entity.Order;
import com.canteengo.model.enums.OrderSource;
import com.canteengo.model.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findByShortIdAndFoodcourtId(String shortId, UUID foodcourtId);

    Optional<Order> findByShortId(String shortId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id AND o.user.id = :userId")
    Optional<Order> findByIdAndUserIdForUpdate(@Param("id") UUID id, @Param("userId") UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByShortId(String shortId);

    /* === TWO-STEP PAGINATION: Step 1 — ID-only queries (apply LIMIT/OFFSET correctly) === */

    @Query("SELECT o.id FROM Order o WHERE o.canteen.id = :canteenId ORDER BY o.createdAt DESC")
    Page<UUID> findIdsByCanteenIdOrderByCreatedAtDesc(UUID canteenId, Pageable pageable);

    @Query("SELECT o.id FROM Order o WHERE o.foodcourt.id = :foodcourtId ORDER BY o.createdAt DESC")
    Page<UUID> findIdsByFoodcourtIdOrderByCreatedAtDesc(UUID foodcourtId, Pageable pageable);

    @Query("SELECT o.id FROM Order o WHERE o.user.id = :userId ORDER BY o.createdAt DESC")
    Page<UUID> findIdsByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    @Query("SELECT o.id FROM Order o WHERE o.canteen.id = :canteenId AND o.orderStatus = :status ORDER BY o.createdAt DESC")
    Page<UUID> findIdsByCanteenIdAndOrderStatusOrderByCreatedAtDesc(
            UUID canteenId, OrderStatus status, Pageable pageable);

    @Query("SELECT o.id FROM Order o WHERE o.canteen.id = :canteenId AND o.orderSource = :source ORDER BY o.createdAt DESC")
    Page<UUID> findIdsByCanteenIdAndOrderSourceOrderByCreatedAtDesc(
            UUID canteenId, OrderSource source, Pageable pageable);

    @Query("SELECT o.id FROM Order o WHERE o.canteen.id = :canteenId AND o.createdAt BETWEEN :start AND :end ORDER BY o.createdAt DESC")
    Page<UUID> findIdsByCanteenIdAndCreatedAtBetween(
            @Param("canteenId") UUID canteenId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            Pageable pageable);

    /* === TWO-STEP PAGINATION: Step 2 — Full entity fetch with JOIN FETCH (no pagination) === */

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.user LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt WHERE o.id IN :ids ORDER BY o.createdAt DESC")
    List<Order> findAllWithDetailsByIds(List<UUID> ids);

    /* === Non-paginated list queries (safe — no in-memory pagination) === */

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt WHERE o.foodcourt.id = :foodcourtId ORDER BY o.createdAt DESC")
    List<Order> findAllByFoodcourtIdOrderByCreatedAtDesc(UUID foodcourtId);

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt WHERE o.foodcourt.id = :foodcourtId AND o.orderStatus = :orderStatus ORDER BY o.createdAt ASC")
    List<Order> findAllByFoodcourtIdAndOrderStatusOrderByCreatedAtAsc(UUID foodcourtId, OrderStatus orderStatus);

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt WHERE o.foodcourt.id = :foodcourtId AND o.orderStatus IN :statuses ORDER BY o.createdAt ASC")
    List<Order> findAllByFoodcourtIdAndOrderStatusInOrderByCreatedAtAsc(UUID foodcourtId, List<OrderStatus> statuses);

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt WHERE o.foodcourt.id = :foodcourtId AND o.createdAt BETWEEN :start AND :end AND o.orderStatus = :orderStatus ORDER BY o.createdAt ASC")
    List<Order> findAllByFoodcourtIdAndCreatedAtBetweenAndOrderStatusOrderByCreatedAtAsc(
            UUID foodcourtId, LocalDateTime start, LocalDateTime end, OrderStatus orderStatus);

    /* === Single-entity queries (safe — no pagination) === */

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt WHERE o.canteen.id = :canteenId")
    Optional<Order> findByIdAndCanteenId(UUID id, UUID canteenId);

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt WHERE o.foodcourt.id = :foodcourtId")
    Optional<Order> findByIdAndFoodcourtId(UUID id, UUID foodcourtId);

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt LEFT JOIN FETCH o.user WHERE o.user.id = :userId")
    Optional<Order> findByIdAndUserId(UUID id, UUID userId);

    @Query("SELECT SUM(o.totalAmount) FROM Order o " +
           "WHERE o.canteen.id = :canteenId " +
           "AND o.paymentStatus = 'PAID' " +
           "AND o.createdAt BETWEEN :start AND :end")
    Optional<BigDecimal> sumTotalAmountByCanteenIdAndDateRange(
            @Param("canteenId") UUID canteenId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    long countByCanteenIdAndCreatedAtBetween(UUID canteenId, LocalDateTime start, LocalDateTime end);

    @Query("SELECT os.currentSequence FROM OrderSequence os WHERE os.foodcourtId = :foodcourtId AND os.date = :date")
    Optional<Integer> findCurrentSequence(@Param("foodcourtId") UUID foodcourtId, @Param("date") LocalDate date);

    @Modifying
    @Transactional
    @Query("UPDATE OrderSequence os SET os.currentSequence = os.currentSequence + 1 WHERE os.foodcourtId = :foodcourtId AND os.date = :date")
    int incrementOrderCount(@Param("foodcourtId") UUID foodcourtId, @Param("date") LocalDate date);

    @Modifying
    @Transactional
    @Query(value = "INSERT INTO order_sequences (id, foodcourt_id, date, current_sequence) SELECT gen_random_uuid(), :foodcourtId, :date, 0 WHERE NOT EXISTS (SELECT 1 FROM order_sequences WHERE foodcourt_id = :foodcourtId AND date = :date)", nativeQuery = true)
    void insertOrderSequenceIfNotExists(@Param("foodcourtId") UUID foodcourtId, @Param("date") LocalDate date);

    default int incrementDailyOrderCount(UUID foodcourtId, LocalDate date) {
        incrementOrderCount(foodcourtId, date);
        Integer seq = findCurrentSequence(foodcourtId, date).orElse(0);
        if (seq == 0) {
            try {
                insertOrderSequenceIfNotExists(foodcourtId, date);
            } catch (Exception ignored) {}
            seq = findCurrentSequence(foodcourtId, date).orElse(1);
        }
        return seq;
    }
}
