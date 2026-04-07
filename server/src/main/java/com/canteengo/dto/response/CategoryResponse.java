package com.canteengo.dto.response;

import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryResponse {

    private UUID id;
    private String name;
    private String description;
    private UUID canteenId;
    private UUID foodcourtId;
    private boolean isActive;
    private List<FoodResponse> foods;
}
