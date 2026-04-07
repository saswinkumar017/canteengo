package com.canteengo.service;

import com.canteengo.model.entity.OrderItem;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class OrderItemEmailDto {
    private String foodName;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;

    public static OrderItemEmailDto fromEntity(OrderItem item) {
        return OrderItemEmailDto.builder()
                .foodName(item.getFood().getName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .build();
    }
}
