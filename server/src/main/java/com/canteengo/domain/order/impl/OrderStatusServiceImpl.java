package com.canteengo.domain.order.impl;

import com.canteengo.domain.order.OrderStatusService;
import com.canteengo.exception.BusinessRuleException;
import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.OrderItem;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.repository.FoodRepository;
import com.canteengo.repository.OrderRepository;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.util.OrderStatusValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderStatusServiceImpl implements OrderStatusService {

    private final OrderRepository orderRepository;
    private final FoodRepository foodRepository;

    @Override
    @Transactional
    public Order updateStatus(Order order, OrderStatus newStatus, AuthenticatedUser currentUser) {
        OrderStatusValidator.validateTransition(order.getOrderStatus(), newStatus);

        if (newStatus == OrderStatus.CANCELLED) {
            if (order.getPaymentStatus() == PaymentStatus.PAID) {
                order.setPaymentStatus(PaymentStatus.REFUNDED);
            }
            for (OrderItem item : order.getItems()) {
                foodRepository.incrementStock(item.getFood().getId(), item.getQuantity());
                foodRepository.markUnavailableIfOutOfStock(item.getFood().getId());
            }
        }

        order.setOrderStatus(newStatus);

        if (newStatus == OrderStatus.READY && Boolean.TRUE.equals(order.getQrRequired())) {
            order.setCompletedByUserId(currentUser.userId());
            order.setCompletedAt(LocalDateTime.now());
        }

        order = orderRepository.save(order);
        log.info("Order status updated: id={}, oldStatus={}, newStatus={}", order.getId(), order.getOrderStatus(), newStatus);
        return order;
    }

    @Override
    @Transactional
    public Order confirmPayment(Order order) {
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setOrderStatus(OrderStatus.CONFIRMED);
        order.setCompletedByUserId(null);
        order.setCompletedAt(null);
        order = orderRepository.save(order);
        log.info("Order payment confirmed: orderId={}, shortId={}", order.getId(), order.getShortId());
        return order;
    }
}
