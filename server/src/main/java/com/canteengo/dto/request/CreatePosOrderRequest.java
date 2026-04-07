package com.canteengo.dto.request;

import com.canteengo.model.enums.PrintMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePosOrderRequest {

    @NotNull(message = "Canteen ID is required")
    private UUID canteenId;

    @NotNull(message = "Foodcourt ID is required")
    private UUID foodcourtId;

    @NotNull(message = "Order items are required")
    @Size(min = 1, message = "Order must contain at least one item")
    @Valid
    private List<OrderItemRequest> items;

    @Size(max = 300, message = "Notes too long")
    private String notes;

    private PrintMode printMode;
}
