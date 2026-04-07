package com.canteengo.domain.order.impl;

import com.canteengo.domain.order.OrderQueryService;
import com.canteengo.model.entity.Order;
import com.canteengo.model.enums.OrderSource;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderQueryServiceImpl implements OrderQueryService {

    private final OrderRepository orderRepository;

    @Override
    public Optional<Order> findById(UUID id, UUID canteenId, UUID foodcourtId) {
        if (canteenId != null) {
            return orderRepository.findByIdAndCanteenId(id, canteenId);
        } else if (foodcourtId != null) {
            return orderRepository.findByIdAndFoodcourtId(id, foodcourtId);
        }
        return Optional.empty();
    }

    @Override
    public Page<Order> findByCanteen(UUID canteenId, Pageable pageable) {
        Page<UUID> idPage = orderRepository.findIdsByCanteenIdOrderByCreatedAtDesc(canteenId, pageable);
        if (idPage.isEmpty()) {
            return Page.empty(pageable);
        }
        List<Order> orders = orderRepository.findAllWithDetailsByIds(idPage.getContent());
        return new PageImpl<>(orders, pageable, idPage.getTotalElements());
    }

    @Override
    public Page<Order> findByFoodcourt(UUID foodcourtId, Pageable pageable) {
        Page<UUID> idPage = orderRepository.findIdsByFoodcourtIdOrderByCreatedAtDesc(foodcourtId, pageable);
        if (idPage.isEmpty()) {
            return Page.empty(pageable);
        }
        List<Order> orders = orderRepository.findAllWithDetailsByIds(idPage.getContent());
        return new PageImpl<>(orders, pageable, idPage.getTotalElements());
    }

    @Override
    public Page<Order> findByUser(UUID userId, Pageable pageable) {
        Page<UUID> idPage = orderRepository.findIdsByUserIdOrderByCreatedAtDesc(userId, pageable);
        if (idPage.isEmpty()) {
            return Page.empty(pageable);
        }
        List<Order> orders = orderRepository.findAllWithDetailsByIds(idPage.getContent());
        return new PageImpl<>(orders, pageable, idPage.getTotalElements());
    }

    @Override
    public List<Order> findPendingOrders(UUID foodcourtId) {
        return orderRepository.findAllByFoodcourtIdAndOrderStatusOrderByCreatedAtAsc(
                foodcourtId, OrderStatus.CONFIRMED);
    }

    @Override
    public List<Order> findTodaysOrders(UUID foodcourtId) {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().atTime(23, 59, 59);
        return orderRepository.findAllByFoodcourtIdAndCreatedAtBetweenAndOrderStatusOrderByCreatedAtAsc(
                foodcourtId, startOfDay, endOfDay, OrderStatus.CONFIRMED);
    }

    @Override
    public List<Order> findLiveOrders(UUID foodcourtId) {
        return orderRepository.findAllByFoodcourtIdAndOrderStatusInOrderByCreatedAtAsc(
                foodcourtId, List.of(OrderStatus.CONFIRMED, OrderStatus.PREPARING));
    }

    @Override
    public Page<Order> findCanteenOrders(UUID canteenId, OrderStatus status, OrderSource source,
                                          LocalDateTime start, LocalDateTime end, Pageable pageable) {
        Page<UUID> idPage;
        if (status != null) {
            idPage = orderRepository.findIdsByCanteenIdAndOrderStatusOrderByCreatedAtDesc(canteenId, status, pageable);
        } else if (source != null) {
            idPage = orderRepository.findIdsByCanteenIdAndOrderSourceOrderByCreatedAtDesc(canteenId, source, pageable);
        } else if (start != null && end != null) {
            idPage = orderRepository.findIdsByCanteenIdAndCreatedAtBetween(canteenId, start, end, pageable);
        } else {
            idPage = orderRepository.findIdsByCanteenIdOrderByCreatedAtDesc(canteenId, pageable);
        }
        if (idPage.isEmpty()) {
            return Page.empty(pageable);
        }
        List<Order> orders = orderRepository.findAllWithDetailsByIds(idPage.getContent());
        return new PageImpl<>(orders, pageable, idPage.getTotalElements());
    }

    @Override
    public RevenueSummary getRevenueSummary(UUID canteenId, LocalDateTime start, LocalDateTime end) {
        BigDecimal totalRevenue = orderRepository.sumTotalAmountByCanteenIdAndDateRange(canteenId, start, end)
                .orElse(BigDecimal.ZERO);
        long orderCount = orderRepository.countByCanteenIdAndCreatedAtBetween(canteenId, start, end);
        return new RevenueSummary(start, end, totalRevenue, orderCount);
    }
}
