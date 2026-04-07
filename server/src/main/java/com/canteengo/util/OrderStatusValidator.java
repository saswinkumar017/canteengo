package com.canteengo.util;

import com.canteengo.exception.BusinessRuleException;
import com.canteengo.model.enums.OrderStatus;

public final class OrderStatusValidator {

    private OrderStatusValidator() {}

    public static void validateTransition(OrderStatus from, OrderStatus to) {
        if (!canTransitionTo(from, to)) {
            throw new BusinessRuleException("Invalid status transition from " + from + " to " + to);
        }
    }

    public static boolean canTransitionTo(OrderStatus from, OrderStatus to) {
        return switch (from) {
            case PENDING_PAYMENT -> to == OrderStatus.CONFIRMED || to == OrderStatus.CANCELLED;
            case CONFIRMED -> to == OrderStatus.PREPARING || to == OrderStatus.CANCELLED;
            case PREPARING -> to == OrderStatus.READY || to == OrderStatus.CANCELLED;
            case READY -> to == OrderStatus.PICKED_UP || to == OrderStatus.CANCELLED;
            case PICKED_UP, CANCELLED -> false;
        };
    }
}
