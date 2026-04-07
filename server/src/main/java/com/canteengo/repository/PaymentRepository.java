package com.canteengo.repository;

import com.canteengo.model.entity.Payment;
import com.canteengo.model.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByOrderId(UUID orderId);

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.razorpayOrderId = :razorpayOrderId")
    Optional<Payment> findByRazorpayOrderIdForUpdate(@Param("razorpayOrderId") String razorpayOrderId);

    Optional<Payment> findByRazorpayPaymentId(String razorpayPaymentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.order.id = :orderId")
    Optional<Payment> findByOrderIdForUpdate(@Param("orderId") UUID orderId);

    @Query("SELECT p FROM Payment p WHERE p.order.id = :orderId AND p.order.canteen.id = :canteenId")
    Optional<Payment> findByOrderIdAndCanteenId(
            @Param("orderId") UUID orderId,
            @Param("canteenId") UUID canteenId);

    boolean existsByRazorpayOrderId(String razorpayOrderId);

    @Query("SELECT p FROM Payment p WHERE p.order.canteen.id = :canteenId")
    Page<Payment> findAllByCanteenId(
            @Param("canteenId") UUID canteenId,
            Pageable pageable);

    @Query("SELECT p FROM Payment p WHERE p.order.canteen.id = :canteenId AND p.paymentStatus = :status")
    Page<Payment> findAllByCanteenIdAndStatus(
            @Param("canteenId") UUID canteenId,
            @Param("status") PaymentStatus status,
            Pageable pageable);

    @Query("SELECT p FROM Payment p WHERE p.order.canteen.id = :canteenId " +
           "AND p.paymentStatus = :status AND p.createdAt BETWEEN :start AND :end")
    Page<Payment> findAllByCanteenIdAndStatusAndDateRange(
            @Param("canteenId") UUID canteenId,
            @Param("status") PaymentStatus status,
            @Param("start") java.time.LocalDateTime start,
            @Param("end") java.time.LocalDateTime end,
            Pageable pageable);
}
