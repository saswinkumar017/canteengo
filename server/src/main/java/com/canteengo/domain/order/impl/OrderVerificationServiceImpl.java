package com.canteengo.domain.order.impl;

import com.canteengo.domain.order.OrderVerificationService;
import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.model.entity.Order;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.repository.OrderRepository;
import com.canteengo.security.dto.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderVerificationServiceImpl implements OrderVerificationService {

    private final OrderRepository orderRepository;

    @Override
    public OrderVerificationResult verifyByShortId(String shortId, AuthenticatedUser currentUser) {
        Order order = orderRepository.findByShortIdAndFoodcourtId(shortId, currentUser.foodcourtId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with ID: " + shortId));

        if (order.getOrderStatus() == OrderStatus.PICKED_UP) {
            return new OrderVerificationResult(order, true, "Order already picked up");
        }

        if (order.getOrderStatus() != OrderStatus.READY) {
            throw new BusinessRuleException("Order is not ready for pickup. Current status: " + order.getOrderStatus());
        }

        return new OrderVerificationResult(order, false, null);
    }
}
