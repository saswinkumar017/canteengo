package com.canteengo.controller;

import com.canteengo.dto.request.CreateCategoryRequest;
import com.canteengo.dto.request.CreateFoodRequest;
import com.canteengo.dto.request.UpdateFoodAvailabilityRequest;
import com.canteengo.dto.request.UpdateFoodRequest;
import com.canteengo.dto.response.ApiResponse;
import com.canteengo.dto.response.CategoryResponse;
import com.canteengo.dto.response.FoodResponse;
import com.canteengo.dto.response.MenuResponse;
import com.canteengo.security.annotation.CurrentUser;
import com.canteengo.security.annotation.RequireCanteenScope;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.security.SecurityUtils;
import com.canteengo.service.MenuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/menu")
@RequiredArgsConstructor
@Tag(name = "Menu", description = "Menu and food management")
public class MenuController {

    private final MenuService menuService;
    private final SecurityUtils securityUtils;

    @GetMapping("/canteen/{canteenId}/categories")
    @Operation(summary = "List categories by canteen")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> listCategoriesByCanteen(@PathVariable UUID canteenId) {
        List<CategoryResponse> categories = menuService.listCategoriesByCanteen(canteenId).stream()
                .map(this::toCategoryResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(categories, "Categories retrieved successfully"));
    }

    @GetMapping("/foodcourt/{foodcourtId}/categories")
    @Operation(summary = "List categories by foodcourt")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> listCategoriesByFoodcourt(@PathVariable UUID foodcourtId) {
        List<CategoryResponse> categories = menuService.listCategoriesByFoodcourt(foodcourtId).stream()
                .map(this::toCategoryResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(categories, "Categories retrieved successfully"));
    }

    @GetMapping("/canteen/{canteenId}")
    @Operation(summary = "Get full menu for a canteen")
    public ResponseEntity<ApiResponse<MenuResponse>> getMenuByCanteen(@PathVariable UUID canteenId) {
        var categories = menuService.listCategoriesByCanteen(canteenId);
        var foods = menuService.listFoodsByCanteen(canteenId);

        var categoryResponses = categories.stream()
                .map(c -> {
                    var foodsInCategory = foods.stream()
                            .filter(f -> f.categoryId() != null && f.categoryId().equals(c.id()))
                            .map(this::toFoodResponse)
                            .toList();
                    return toCategoryResponseWithFoods(c, foodsInCategory);
                })
                .toList();

        MenuResponse menu = MenuResponse.builder()
                .canteenId(canteenId)
                .categories(categoryResponses)
                .fetchedAt(LocalDateTime.now())
                .build();
        return ResponseEntity.ok(ApiResponse.success(menu, "Menu retrieved successfully"));
    }

    @GetMapping("/category/{id}")
    @Operation(summary = "Get category by ID")
    public ResponseEntity<ApiResponse<CategoryResponse>> getCategory(@PathVariable UUID id) {
        return menuService.getCategoryById(id)
                .map(c -> ResponseEntity.ok(ApiResponse.success(toCategoryResponse(c), "Category retrieved successfully")))
                .orElse(ResponseEntity.ok(ApiResponse.error("Category not found")));
    }

    @PostMapping("/category")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Create a new category")
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(
            @Valid @RequestBody CreateCategoryRequest request,
            @CurrentUser AuthenticatedUser currentUser) {
        var svcRequest = new MenuService.CategoryRequest(
                request.getName(), request.getDescription());
        var category = menuService.createCategory(
                svcRequest,
                currentUser.canteenId(),
                request.getFoodcourtId() != null ? request.getFoodcourtId() : currentUser.foodcourtId()
        );
        return ResponseEntity.ok(ApiResponse.success(toCategoryResponse(category), "Category created successfully"));
    }

    @PutMapping("/category/{id}")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Update a category")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(
            @PathVariable UUID id,
            @Valid @RequestBody CreateCategoryRequest request,
            @CurrentUser AuthenticatedUser currentUser) {
        var svcRequest = new MenuService.CategoryRequest(
                request.getName(), request.getDescription());
        var category = menuService.updateCategory(
                id,
                svcRequest,
                currentUser.canteenId(),
                request.getFoodcourtId() != null ? request.getFoodcourtId() : currentUser.foodcourtId()
        );
        return ResponseEntity.ok(ApiResponse.success(toCategoryResponse(category), "Category updated successfully"));
    }

    @DeleteMapping("/category/{id}")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Deactivate a category")
    public ResponseEntity<ApiResponse<Void>> deactivateCategory(@PathVariable UUID id) {
        menuService.deactivateCategory(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Category deactivated successfully"));
    }

    @GetMapping("/food/{id}")
    @Operation(summary = "Get food item by ID")
    public ResponseEntity<ApiResponse<FoodResponse>> getFood(@PathVariable UUID id) {
        return menuService.getFoodById(id)
                .map(f -> ResponseEntity.ok(ApiResponse.success(toFoodResponse(f), "Food retrieved successfully")))
                .orElse(ResponseEntity.ok(ApiResponse.error("Food not found")));
    }

    @PostMapping("/food")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Create a new food item")
    public ResponseEntity<ApiResponse<FoodResponse>> createFood(
            @Valid @RequestBody CreateFoodRequest request,
            @CurrentUser AuthenticatedUser currentUser) {
        var svcRequest = new MenuService.FoodRequest(
                request.getName(),
                request.getDescription(),
                request.getPrice(),
                request.getImageUrl(),
                request.getCategoryId(),
                currentUser.canteenId(),
                request.getFoodcourtId() != null ? request.getFoodcourtId() : currentUser.foodcourtId(),
                request.getInitialStockCount()
        );
        var food = menuService.createFood(svcRequest);
        return ResponseEntity.ok(ApiResponse.success(toFoodResponse(food), "Food created successfully"));
    }

    @PutMapping("/food/{id}")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Update a food item")
    public ResponseEntity<ApiResponse<FoodResponse>> updateFood(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateFoodRequest request) {
        var svcRequest = new MenuService.FoodRequest(
                request.getName(),
                request.getDescription(),
                request.getPrice(),
                request.getImageUrl(),
                null,
                null,
                null,
                null
        );
        var food = menuService.updateFood(id, svcRequest);
        return ResponseEntity.ok(ApiResponse.success(toFoodResponse(food), "Food updated successfully"));
    }

    @PatchMapping("/food/{id}/availability")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Toggle food availability")
    public ResponseEntity<ApiResponse<Void>> toggleAvailability(@PathVariable UUID id) {
        menuService.toggleAvailability(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Availability toggled successfully"));
    }

    @DeleteMapping("/categories/{id}")
    @RequireCanteenScope
    @Operation(summary = "Permanently delete a category")
    public ResponseEntity<Void> hardDeleteCategory(@PathVariable UUID id) {
        menuService.hardDeleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/foods/{id}")
    @RequireCanteenScope
    @Operation(summary = "Permanently delete a food item")
    public ResponseEntity<Void> hardDeleteFood(@PathVariable UUID id) {
        menuService.hardDeleteFood(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/food/{id}/stock")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Update food stock count")
    public ResponseEntity<ApiResponse<Void>> updateStock(
            @PathVariable UUID id,
            @RequestParam Integer stockCount) {
        menuService.updateStock(id, stockCount);
        return ResponseEntity.ok(ApiResponse.success(null, "Stock updated successfully"));
    }

    private CategoryResponse toCategoryResponse(MenuService.CategoryResponse c) {
        return CategoryResponse.builder()
                .id(c.id())
                .name(c.name())
                .description(c.description())
                .isActive(c.isActive() != null && c.isActive())
                .build();
    }

    private CategoryResponse toCategoryResponseWithFoods(MenuService.CategoryResponse c, List<FoodResponse> foods) {
        return CategoryResponse.builder()
                .id(c.id())
                .name(c.name())
                .description(c.description())
                .isActive(c.isActive() != null && c.isActive())
                .foods(foods)
                .build();
    }

    private FoodResponse toFoodResponse(MenuService.FoodResponse f) {
        return FoodResponse.builder()
                .id(f.id())
                .name(f.name())
                .description(f.description())
                .price(f.price())
                .imageUrl(f.imageUrl())
                .isAvailable(f.isAvailable() != null && f.isAvailable())
                .stockCount(f.stockCount())
                .categoryId(f.categoryId())
                .canteenId(f.canteenId())
                .foodcourtId(f.foodcourtId())
                .build();
    }
}
