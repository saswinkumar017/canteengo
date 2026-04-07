package com.canteengo.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
public class CreateFoodcourtRequest {

    @NotBlank(message = "Foodcourt name is required")
    @Size(max = 200, message = "Name too long")
    private String name;

    @Size(max = 500, message = "Description too long")
    private String description;
}
