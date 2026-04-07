package com.canteengo.event;

import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.OrderItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record OrderPaymentSuccessEvent(
        UUID orderId,
        String shortId,
        String userEmail,
        String userName,
        String foodcourtName,
        List<OrderItemSnapshot> items,
        BigDecimal totalAmount
) {
    public static OrderPaymentSuccessEvent from(Order order, List<OrderItem> items) {
        List<OrderItemSnapshot> snapshots = new ArrayList<>();
        for (OrderItem item : items) {
            snapshots.add(new OrderItemSnapshot(
                    item.getFood().getName(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getSubtotal()
            ));
        }

        return new OrderPaymentSuccessEvent(
                order.getId(),
                order.getShortId(),
                order.getUser() != null ? order.getUser().getEmail() : null,
                order.getUser() != null ? order.getUser().getName() : null,
                order.getFoodcourt().getName(),
                snapshots,
                order.getTotalAmount()
        );
    }

    public record OrderItemSnapshot(
            String foodName,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal
    ) {}
}
