package com.canteengo.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateFoodRequest {

    @NotBlank(message = "Food name is required")
    @Size(max = 200, message = "Name too long")
    private String name;

    @Size(max = 500, message = "Description too long")
    private String description;

    @NotNull(message = "Price is required")
    @Positive(message = "Price must be greater than zero")
    @Digits(integer = 8, fraction = 2, message = "Price format invalid")
    private BigDecimal price;

    private String imageUrl;

    @NotNull(message = "Category ID is required")
    private UUID categoryId;

    private UUID foodcourtId;

    @PositiveOrZero(message = "Initial stock cannot be negative")
    private Integer initialStockCount;
}
