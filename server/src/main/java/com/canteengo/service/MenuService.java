package com.canteengo.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MenuService {

    record CategoryRequest(String name, String description) {}

    record FoodRequest(String name, String description, java.math.BigDecimal price, String imageUrl, UUID categoryId, UUID canteenId, UUID foodcourtId, Integer stockCount) {}

    record CategoryResponse(UUID id, String name, String description, Boolean isActive) {}

    record FoodResponse(UUID id, String name, String description, java.math.BigDecimal price, String imageUrl, Boolean isAvailable, Integer stockCount, UUID categoryId, String categoryName, UUID canteenId, UUID foodcourtId) {}

    List<CategoryResponse> listCategoriesByCanteen(UUID canteenId);

    List<CategoryResponse> listCategoriesByFoodcourt(UUID foodcourtId);

    Optional<CategoryResponse> getCategoryById(UUID id);

    CategoryResponse createCategory(CategoryRequest request, UUID canteenId, UUID foodcourtId);

    CategoryResponse updateCategory(UUID id, CategoryRequest request, UUID canteenId, UUID foodcourtId);

    void deactivateCategory(UUID id);

    void hardDeleteCategory(UUID id);

    void hardDeleteFood(UUID id);

    List<FoodResponse> listFoodsByCanteen(UUID canteenId);

    List<FoodResponse> listFoodsByFoodcourt(UUID foodcourtId);

    List<FoodResponse> listFoodsByCategory(UUID categoryId);

    Optional<FoodResponse> getFoodById(UUID id);

    FoodResponse createFood(FoodRequest request);

    FoodResponse updateFood(UUID id, FoodRequest request);

    void toggleAvailability(UUID id);

    void updateStock(UUID id, Integer stockCount);
}
