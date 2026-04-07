package com.canteengo.dto.request;

import com.canteengo.model.enums.StockTrackingMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
public class UpdateCanteenSettingsRequest {

    private Boolean sharedMenuMode;

    private StockTrackingMode stockTrackingMode;

    private Boolean multiFoodcourtOrdering;

    @Min(value = 1, message = "Max order items must be at least 1")
    @Max(value = 50, message = "Max order items cannot exceed 50")
    private Integer maxOrderItems;
}
