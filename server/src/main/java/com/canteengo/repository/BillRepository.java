package com.canteengo.repository;

import com.canteengo.model.entity.Bill;
import com.canteengo.model.enums.BillType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BillRepository extends JpaRepository<Bill, UUID> {

    @Query("SELECT DISTINCT b FROM Bill b LEFT JOIN FETCH b.order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt WHERE b.order.id = :orderId")
    Optional<Bill> findByOrderId(UUID orderId);

    @Query("SELECT DISTINCT b FROM Bill b LEFT JOIN FETCH b.order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt WHERE b.billNumber = :billNumber")
    Optional<Bill> findByBillNumber(String billNumber);

    @Query("SELECT DISTINCT b FROM Bill b LEFT JOIN FETCH b.order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt WHERE b.order.id = :orderId AND b.order.canteen.id = :canteenId")
    Optional<Bill> findByOrderIdAndCanteenId(
            @Param("orderId") UUID orderId,
            @Param("canteenId") UUID canteenId);

    /* TWO-STEP PAGINATION: Step 1 — ID-only query (correct LIMIT/OFFSET) */
    @Query("SELECT b.id FROM Bill b JOIN b.order o WHERE b.billType = :billType AND o.canteen.id = :canteenId ORDER BY b.createdAt DESC")
    Page<UUID> findIdsByBillTypeAndOrderCanteenId(BillType billType, UUID canteenId, Pageable pageable);

    /* TWO-STEP PAGINATION: Step 2 — Full entity fetch with JOIN FETCH */
    @Query("SELECT DISTINCT b FROM Bill b LEFT JOIN FETCH b.order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.canteen LEFT JOIN FETCH o.foodcourt WHERE b.id IN :ids ORDER BY b.createdAt DESC")
    List<Bill> findAllWithDetailsByIds(List<UUID> ids);
}
