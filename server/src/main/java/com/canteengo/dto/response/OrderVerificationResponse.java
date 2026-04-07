package com.canteengo.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderVerificationResponse {
    private boolean alreadyDelivered;
    private String message;
    private UUID orderId;
    private String shortId;
    private String orderStatus;
    private UUID canteenId;
    private UUID foodcourtId;
    private BigDecimal totalAmount;
    private List<OrderItemResponse> items;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime deliveredAt;

    private String deliveredBy;

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderItemResponse {
        private String foodName;
        private Integer quantity;
        private BigDecimal subtotal;
    }
}
