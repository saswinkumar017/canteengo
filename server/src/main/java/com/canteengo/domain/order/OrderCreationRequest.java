package com.canteengo.domain.order;

import com.canteengo.model.entity.Order;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderCreationRequest(
        UUID canteenId,
        UUID foodcourtId,
        String orderSource,
        String paymentMethod,
        List<OrderItemRequest> items,
        String notes,
        Boolean qrRequired
) {
    public record OrderItemRequest(UUID foodId, int quantity) {}
}
