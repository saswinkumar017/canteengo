package com.canteengo.domain.order;

import com.canteengo.model.entity.Order;
import com.canteengo.model.enums.OrderSource;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.security.dto.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderQueryService {
    Optional<Order> findById(UUID id, UUID canteenId, UUID foodcourtId);
    Page<Order> findByCanteen(UUID canteenId, Pageable pageable);
    Page<Order> findByFoodcourt(UUID foodcourtId, Pageable pageable);
    Page<Order> findByUser(UUID userId, Pageable pageable);
    List<Order> findPendingOrders(UUID foodcourtId);
    List<Order> findTodaysOrders(UUID foodcourtId);
    List<Order> findLiveOrders(UUID foodcourtId);
    Page<Order> findCanteenOrders(UUID canteenId, OrderStatus status, OrderSource source, LocalDateTime start, LocalDateTime end, Pageable pageable);
    RevenueSummary getRevenueSummary(UUID canteenId, LocalDateTime start, LocalDateTime end);

    record RevenueSummary(LocalDateTime startDate, LocalDateTime endDate, BigDecimal totalRevenue, Long orderCount) {}
}
