package com.canteengo.module.order;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderModuleEvent {

    public enum Type {
        ORDER_CREATED,
        ORDER_CONFIRMED,
        ORDER_STATUS_CHANGED,
        ORDER_CANCELLED,
        ORDER_PICKED_UP
    }

    private Type type;
    private String orderId;
    private String shortId;
    private String userId;
    private String canteenId;
    private String foodcourtId;
    private String status;
    private String paymentStatus;
    private java.math.BigDecimal totalAmount;
    private long timestamp;

    public static OrderModuleEvent of(Type type, String orderId, String shortId,
                                       String userId, String canteenId, String foodcourtId,
                                       String status, String paymentStatus, java.math.BigDecimal totalAmount) {
        return OrderModuleEvent.builder()
                .type(type)
                .orderId(orderId)
                .shortId(shortId)
                .userId(userId)
                .canteenId(canteenId)
                .foodcourtId(foodcourtId)
                .status(status)
                .paymentStatus(paymentStatus)
                .totalAmount(totalAmount)
                .timestamp(System.currentTimeMillis())
                .build();
    }
}
