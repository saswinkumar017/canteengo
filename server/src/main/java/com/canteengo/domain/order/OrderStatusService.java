package com.canteengo.domain.order;

import com.canteengo.model.entity.Order;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.security.dto.AuthenticatedUser;

public interface OrderStatusService {
    Order updateStatus(Order order, OrderStatus newStatus, AuthenticatedUser currentUser);
    Order confirmPayment(Order order);
}
