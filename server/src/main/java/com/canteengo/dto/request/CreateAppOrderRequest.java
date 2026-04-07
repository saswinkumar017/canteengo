package com.canteengo.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAppOrderRequest {

    @NotNull(message = "Canteen ID is required")
    private UUID canteenId;

    @NotNull(message = "Foodcourt ID is required")
    private UUID foodcourtId;

    private String paymentMethod;

    @NotNull(message = "Order items are required")
    @Size(min = 1, message = "Order must have at least one item")
    @Valid
    private List<OrderItemRequest> items;

    private Boolean qrRequired;

    @Size(max = 300)
    private String notes;
}
