package com.canteengo.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LookupOrderRequest {

    @NotBlank(message = "Order reference is required")
    @Size(min = 6, max = 6, message = "Order reference must be exactly 6 characters")
    @Pattern(regexp = "^[A-Za-z2-9]{6}$", message = "Invalid order reference format")
    private String shortId;
}
